/**
 * BBMP Digital Suggestion Box – Authentication & Session Management
 */

const Auth = {
  countdownTimer: null,
  cooldownSeconds: 45,

  initCitizenLoginForm() {
    const sendOtpBtn = document.getElementById('btn-send-otp');
    const verifyOtpBtn = document.getElementById('btn-verify-otp');
    const resendOtpBtn = document.getElementById('btn-resend-otp');
    const mobileInput = document.getElementById('input-mobile');
    const otpInput = document.getElementById('input-otp');
    const otpSection = document.getElementById('section-otp-verify');
    const mobileSection = document.getElementById('section-mobile-input');

    if (mobileInput) {
      mobileInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
          e.preventDefault();
          sendOtpBtn?.click();
        }
      });
    }

    if (otpInput) {
      otpInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
          e.preventDefault();
          verifyOtpBtn?.click();
        }
      });
    }

    if (!sendOtpBtn) return;

    sendOtpBtn.addEventListener('click', async () => {
      const mobile = mobileInput.value.trim();
      if (!this.isValidIndianMobile(mobile)) {
        this.showError('Please enter a valid 10-digit Indian mobile number (e.g. 7483788227).');
        return;
      }

      try {
        sendOtpBtn.disabled = true;
        sendOtpBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Sending OTP...';

        const result = await Api.post('/auth/send-otp', { mobileNumber: mobile });

        // Transition to OTP verification screen
        mobileSection.classList.add('d-none');
        otpSection.classList.remove('d-none');
        document.getElementById('display-mobile-number').innerText = '+91 ' + mobile;

        // Display animated SMS notification banner with chime
        if (result && result.devOtp) {
          this.showSmsToast(result.devOtp);
          if (otpInput) {
            otpInput.value = '';
            otpInput.focus();
          }
        } else {
          this.showSuccess('Verification OTP dispatched to +91 ' + mobile + '.');
          if (otpInput) {
            otpInput.value = '';
            otpInput.focus();
          }
        }

        this.startCooldown(result.cooldownSeconds || 45);
      } catch (err) {
        this.showError(err.message);
      } finally {
        sendOtpBtn.disabled = false;
        sendOtpBtn.innerHTML = 'Send Verification OTP <i class="bi bi-arrow-right ms-2"></i>';
      }
    });

    if (verifyOtpBtn) {
      verifyOtpBtn.addEventListener('click', async () => {
        const mobile = mobileInput.value.trim();
        const otp = otpInput.value.trim();
        const fullName = document.getElementById('input-fullname')?.value.trim();
        const email = document.getElementById('input-email')?.value.trim();
        const wardNumber = document.getElementById('select-ward')?.value;

        if (!otp || otp.length !== 6) {
          this.showError('Please enter the 6-digit OTP received on your mobile.');
          return;
        }

        try {
          verifyOtpBtn.disabled = true;
          verifyOtpBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Verifying...';

          const authResponse = await Api.post('/auth/verify-otp', {
            mobileNumber: mobile,
            otp: otp,
            fullName: fullName || null,
            email: email || null,
            wardNumber: wardNumber ? parseInt(wardNumber) : null
          });

          Api.setAuth(authResponse);

          // Redirect to citizen dashboard or redirect URL
          const params = new URLSearchParams(window.location.search);
          const redirect = params.get('redirect') || '/citizen-dashboard.html';
          window.location.href = redirect;
        } catch (err) {
          this.showError(err.message);
        } finally {
          verifyOtpBtn.disabled = false;
          verifyOtpBtn.innerHTML = 'Verify OTP &amp; Continue <i class="bi bi-shield-check ms-2"></i>';
        }
      });
    }

    if (resendOtpBtn) {
      resendOtpBtn.addEventListener('click', async () => {
        const mobile = mobileInput.value.trim();
        try {
          resendOtpBtn.disabled = true;
          const result = await Api.post('/auth/send-otp', { mobileNumber: mobile });
          if (result && result.devOtp) {
            this.showSmsToast(result.devOtp);
            this.showSuccess('A fresh OTP has been dispatched.');
          } else {
            this.showSuccess('A fresh OTP has been dispatched to your mobile.');
          }

          if (otpInput) {
            otpInput.value = '';
            otpInput.focus();
          }
          this.startCooldown(result.cooldownSeconds || 45);
        } catch (err) {
          this.showError(err.message);
        }
      });
    }

    // Copy & Auto-fill button on the incoming SMS toast
    const copyToastBtn = document.getElementById('btn-copy-toast-otp');
    if (copyToastBtn) {
      copyToastBtn.addEventListener('click', () => {
        const code = document.getElementById('toast-otp-code')?.innerText;
        if (code && otpInput) {
          otpInput.value = code;
          otpInput.focus();
          try { navigator.clipboard?.writeText(code); } catch(e) {}
          copyToastBtn.innerHTML = '<i class="bi bi-check2 me-1 text-success"></i>Auto-filled!';
          setTimeout(() => {
            copyToastBtn.innerHTML = '<i class="bi bi-clipboard-check me-1"></i>Copy &amp; Auto-fill OTP';
          }, 2000);
        }
      });
    }

    // Edit mobile link
    const btnEditMobile = document.getElementById('btn-edit-mobile');
    if (btnEditMobile) {
      btnEditMobile.addEventListener('click', (e) => {
        e.preventDefault();
        otpSection.classList.add('d-none');
        mobileSection.classList.remove('d-none');
        if (this.countdownTimer) clearInterval(this.countdownTimer);
      });
    }
  },

  playNotificationSound() {
    try {
      const AudioCtx = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtx) return;
      const ctx = new AudioCtx();
      if (ctx.state === 'suspended') {
        ctx.resume();
      }
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.type = 'sine';

      const now = ctx.currentTime;
      osc.frequency.setValueAtTime(587.33, now); // D5
      osc.frequency.setValueAtTime(880, now + 0.12); // A5

      gain.gain.setValueAtTime(0.18, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.35);

      osc.start(now);
      osc.stop(now + 0.35);
    } catch (e) {
      // Audio autoplay restrictions or unsupported
    }
  },

  showSmsToast(otp) {
    const toast = document.getElementById('incoming-sms-toast');
    const toastCode = document.getElementById('toast-otp-code');
    if (!toast) return;
    if (toastCode) toastCode.innerText = otp;
    toast.classList.remove('d-none');
    toast.classList.remove('toast-slide-down');
    void toast.offsetWidth; // trigger reflow
    toast.classList.add('toast-slide-down');
    this.playNotificationSound();
  },

  initOfficialLoginForm() {
    const loginForm = document.getElementById('form-official-login');
    if (!loginForm) return;

    loginForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const identifier = document.getElementById('official-identifier').value.trim();
      const password = document.getElementById('official-password').value;
      const submitBtn = loginForm.querySelector('button[type="submit"]');

      if (!identifier || !password) {
        this.showError('Please enter both your official email/mobile and password.');
        return;
      }

      try {
        submitBtn.disabled = true;
        submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Authenticating...';

        const authResponse = await Api.post('/auth/login-official', {
          identifier: identifier,
          password: password
        });

        Api.setAuth(authResponse);

        if (authResponse.role === 'ADMIN' || authResponse.role === 'SUPER_ADMIN') {
          window.location.href = '/official-dashboard.html';
        } else {
          window.location.href = '/official-dashboard.html';
        }
      } catch (err) {
        this.showError(err.message);
      } finally {
        submitBtn.disabled = false;
        submitBtn.innerHTML = 'Sign In to Official Portal <i class="bi bi-box-arrow-in-right ms-2"></i>';
      }
    });
  },

  startCooldown(seconds) {
    const resendBtn = document.getElementById('btn-resend-otp');
    const timerSpan = document.getElementById('resend-timer-seconds');
    if (!resendBtn || !timerSpan) return;

    resendBtn.disabled = true;
    let remaining = seconds;
    timerSpan.innerText = `(${remaining}s)`;

    if (this.countdownTimer) clearInterval(this.countdownTimer);

    this.countdownTimer = setInterval(() => {
      remaining--;
      if (remaining <= 0) {
        clearInterval(this.countdownTimer);
        resendBtn.disabled = false;
        timerSpan.innerText = '';
      } else {
        timerSpan.innerText = `(${remaining}s)`;
      }
    }, 1000);
  },

  isValidIndianMobile(mobile) {
    return /^[6-9]\d{9}$/.test(mobile);
  },

  requireRole(allowedRoles) {
    const user = Api.getUser();
    const token = Api.getToken();

    if (!token || !user) {
      const isOfficialPage = window.location.pathname.includes('official') || window.location.pathname.includes('admin') || window.location.pathname.includes('complaint');
      window.location.href = isOfficialPage ? '/official-login.html' : '/citizen-login.html?redirect=' + encodeURIComponent(window.location.pathname);
      return false;
    }

    if (!allowedRoles.includes(user.role)) {
      alert('Access Restricted: You do not have authorization to view this government dashboard.');
      window.location.href = user.role === 'CITIZEN' ? '/citizen-dashboard.html' : '/official-dashboard.html';
      return false;
    }

    return true;
  },

  updateHeaderProfile() {
    const user = Api.getUser();
    const userNameSpan = document.getElementById('header-user-name');
    const userRoleSpan = document.getElementById('header-user-role');
    const logoutBtn = document.getElementById('btn-logout');

    if (userNameSpan && user) {
      userNameSpan.innerText = user.name || user.mobile;
    }
    if (userRoleSpan && user) {
      userRoleSpan.innerText = user.role.replace('_', ' ');
    }

    if (logoutBtn) {
      logoutBtn.addEventListener('click', (e) => {
        e.preventDefault();
        Api.clearAuth();
        window.location.href = '/index.html';
      });
    }
  },

  showError(message) {
    const alertBox = document.getElementById('auth-alert');
    if (alertBox) {
      alertBox.className = 'alert alert-danger alert-dismissible fade show';
      alertBox.innerHTML = `<i class="bi bi-exclamation-triangle-fill me-2"></i>${escapeHtml(message)}<button type="button" class="btn-close" data-bs-dismiss="alert"></button>`;
      alertBox.classList.remove('d-none');
    } else {
      alert(message);
    }
  },

  showSuccess(message) {
    const alertBox = document.getElementById('auth-alert');
    if (alertBox) {
      alertBox.className = 'alert alert-success alert-dismissible fade show';
      alertBox.innerHTML = `<i class="bi bi-check-circle-fill me-2"></i>${escapeHtml(message)}<button type="button" class="btn-close" data-bs-dismiss="alert"></button>`;
      alertBox.classList.remove('d-none');
    }
  }
};

document.addEventListener('DOMContentLoaded', () => {
  Auth.updateHeaderProfile();
});
