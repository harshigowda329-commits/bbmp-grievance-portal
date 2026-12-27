/**
 * BBMP Digital Suggestion Box – Central API Client
 */

const API_BASE = '/api';

const Api = {
  getToken() {
    return localStorage.getItem('bbmp_auth_token');
  },

  setAuth(data) {
    localStorage.setItem('bbmp_auth_token', data.token);
    localStorage.setItem('bbmp_user', JSON.stringify({
      id: data.userId,
      mobile: data.mobileNumber,
      name: data.fullName,
      email: data.email,
      role: data.role,
      ward: data.wardNumber,
      department: data.departmentName
    }));
  },

  getUser() {
    const raw = localStorage.getItem('bbmp_user');
    return raw ? JSON.parse(raw) : null;
  },

  clearAuth() {
    localStorage.removeItem('bbmp_auth_token');
    localStorage.removeItem('bbmp_user');
  },

  async request(endpoint, options = {}) {
    const headers = options.headers || {};

    if (!(options.body instanceof FormData)) {
      headers['Content-Type'] = 'application/json';
    }

    const token = this.getToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    const config = {
      ...options,
      headers
    };

    try {
      const response = await fetch(`${API_BASE}${endpoint}`, config);

      if (response.status === 401) {
        // Session expired or unauthorized
        this.clearAuth();
        if (!window.location.pathname.includes('login') && !window.location.pathname.includes('index')) {
          const isOfficial = window.location.pathname.includes('official') || window.location.pathname.includes('admin') || window.location.pathname.includes('complaint');
          window.location.href = isOfficial ? '/official-login.html?expired=true' : '/citizen-login.html?expired=true';
        }
        throw new Error('Your session has expired. Please log in again.');
      }

      if (response.headers.get('content-type')?.includes('text/csv')) {
        return await response.blob();
      }

      let data = {};
      const text = await response.text();
      try {
        data = text ? JSON.parse(text) : {};
      } catch (e) {
        data = { success: false, message: response.statusText };
      }

      if (!response.ok || data.success === false) {
        throw new Error(data.message || `Request failed (${response.status} ${response.statusText || 'Error'})`);
      }

      return data.data;
    } catch (err) {
      console.error('API Error:', err);
      throw err;
    }
  },

  get(endpoint) {
    return this.request(endpoint, { method: 'GET' });
  },

  post(endpoint, body) {
    return this.request(endpoint, {
      method: 'POST',
      body: body instanceof FormData ? body : JSON.stringify(body)
    });
  },

  put(endpoint, body) {
    return this.request(endpoint, {
      method: 'PUT',
      body: JSON.stringify(body)
    });
  },

  delete(endpoint) {
    return this.request(endpoint, { method: 'DELETE' });
  }
};

function escapeHtml(text) {
  if (text === null || text === undefined) return '';
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
}
window.escapeHtml = escapeHtml;

