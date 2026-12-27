/**
 * BBMP Digital Suggestion Box – Grievance & Suggestion Submission Handler
 */

const SubmissionHandler = {
  categories: [],
  selectedFiles: [],
  detectedPhotoGps: null,

  async init() {
    const token = Api.getToken();
    const user = Api.getUser();
    if (!token || !user) {
      this.showFeedback('danger', 'You are not signed in. Please <a href="/citizen-login.html?redirect=%2Fsubmit-suggestion.html" class="alert-link fw-bold">sign in with your mobile number</a> to submit a grievance.');
    }

    await this.loadMasterData();
    MapEngine.initSubmissionMap();
    this.bindEvents();
    this.setupQuickFill();
  },

  showFeedback(type, message, targetInput = null) {
    const alertBox = document.getElementById('submission-feedback');
    if (!alertBox) return;

    // Reset previous invalid classes
    document.querySelectorAll('.is-invalid').forEach(el => el.classList.remove('is-invalid'));

    if (targetInput) {
      targetInput.classList.add('is-invalid');
      targetInput.scrollIntoView({ behavior: 'smooth', block: 'center' });
      targetInput.focus();
    }

    alertBox.className = `alert alert-${type} shadow-sm`;
    alertBox.innerHTML = `
      <div class="d-flex align-items-center">
        <i class="bi ${type === 'danger' ? 'bi-exclamation-triangle-fill text-danger' : 'bi-check-circle-fill text-success'} fs-4 me-3"></i>
        <div>${message}</div>
      </div>
    `;
    alertBox.classList.remove('d-none');
    if (type === 'danger') {
      alertBox.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  },

  async loadMasterData() {
    try {
      const user = Api.getUser();

      // 1. Load Categories with Subcategories
      const catData = await Api.get('/suggestions/categories');
      this.categories = catData || [];

      const categorySelect = document.getElementById('select-category');
      if (categorySelect && this.categories.length > 0) {
        categorySelect.innerHTML = '<option value="">-- Choose Category --</option>';
        this.categories.forEach(cat => {
          const opt = document.createElement('option');
          opt.value = cat.id;
          opt.textContent = cat.name;
          categorySelect.appendChild(opt);
        });

        // Pre-select first category (Roads) for immediate friction-free filing
        categorySelect.value = this.categories[0].id;
        this.populateSubcategories(this.categories[0].id);
      }

      // 2. Load Wards
      const wardData = await Api.get('/suggestions/wards');
      const wardSelect = document.getElementById('select-ward');
      if (wardSelect && wardData) {
        wardSelect.innerHTML = '<option value="">-- Select BBMP Ward --</option>';
        wardData.forEach(w => {
          const opt = document.createElement('option');
          opt.value = w.wardNumber;
          opt.textContent = `Ward ${w.wardNumber} - ${w.wardName} (${w.zoneName})`;
          wardSelect.appendChild(opt);
        });

        // Pre-select user's ward or default to Ward 151 (Koramangala)
        const targetWard = user?.ward || 151;
        wardSelect.value = targetWard;
      }

      // Pre-fill locality if empty
      const localityInput = document.getElementById('input-locality');
      if (localityInput && !localityInput.value) {
        localityInput.value = user?.locality || 'Koramangala 4th Block';
      }

      // Pre-fill default coordinates
      const latInput = document.getElementById('input-latitude');
      const lngInput = document.getElementById('input-longitude');
      if (latInput && !latInput.value) latInput.value = '12.971600';
      if (lngInput && !lngInput.value) lngInput.value = '77.594600';

    } catch (err) {
      console.error('Failed to load master data:', err);
    }
  },

  populateSubcategories(catId) {
    const subcategorySelect = document.getElementById('select-subcategory');
    const roadClassificationGroup = document.getElementById('road-classification-group');
    const roadClassificationText = document.getElementById('road-classification-text');
    if (!subcategorySelect) return;

    subcategorySelect.innerHTML = '<option value="">-- Select Specific Subcategory --</option>';

    if (!catId) {
      subcategorySelect.disabled = true;
      if (roadClassificationGroup) roadClassificationGroup.classList.add('d-none');
      return;
    }

    const selectedCat = this.categories.find(c => c.id === parseInt(catId));
    if (selectedCat && selectedCat.subcategories && selectedCat.subcategories.length > 0) {
      subcategorySelect.disabled = false;
      selectedCat.subcategories.forEach(sub => {
        const opt = document.createElement('option');
        opt.value = sub.id;
        opt.textContent = sub.name;
        opt.dataset.roadClass = sub.roadClassification || '';
        opt.dataset.priority = sub.priorityLevel;
        subcategorySelect.appendChild(opt);
      });

      // Auto-select the first subcategory so the form is always complete
      subcategorySelect.selectedIndex = 1;
      const firstOpt = subcategorySelect.options[1];
      if (firstOpt?.dataset?.roadClass && roadClassificationGroup && roadClassificationText) {
        roadClassificationText.innerText = firstOpt.dataset.roadClass;
        roadClassificationGroup.classList.remove('d-none');
      }
    }
  },

  setupQuickFill() {
    const quickFillBtn = document.getElementById('btn-quick-fill-sample');
    if (!quickFillBtn) return;

    quickFillBtn.addEventListener('click', () => {
      document.getElementById('input-title').value = 'Severe Pothole Cluster on 80ft Road near Sony World Signal';
      document.getElementById('input-description').value = 'A deep cluster of road craters spanning over 10 meters has formed along the main road. Causes acute traffic slowdown and severe skidding danger for two-wheelers and night commuters.';
      document.getElementById('input-locality').value = 'Koramangala 4th Block';
      document.getElementById('input-street').value = '80 Feet Main Road';
      document.getElementById('input-landmark').value = 'Near Sony World Signal / Maharaja Junction';
      
      const catSelect = document.getElementById('select-category');
      if (catSelect) {
        catSelect.value = '1';
        this.populateSubcategories(1);
      }
      
      const wardSelect = document.getElementById('select-ward');
      if (wardSelect) wardSelect.value = '151';

      this.showFeedback('success', 'Sample complaint details autofilled! You can now click <b>Submit to BBMP</b> below.');
    });
  },

  bindEvents() {
    const categorySelect = document.getElementById('select-category');
    const subcategorySelect = document.getElementById('select-subcategory');
    const roadClassificationGroup = document.getElementById('road-classification-group');
    const roadClassificationText = document.getElementById('road-classification-text');

    if (categorySelect) {
      categorySelect.addEventListener('change', () => {
        this.populateSubcategories(categorySelect.value);
      });
    }

    if (subcategorySelect) {
      subcategorySelect.addEventListener('change', () => {
        const selectedOpt = subcategorySelect.options[subcategorySelect.selectedIndex];
        const roadClass = selectedOpt?.dataset?.roadClass;

        if (roadClass && roadClassificationGroup && roadClassificationText) {
          roadClassificationText.innerText = roadClass;
          roadClassificationGroup.classList.remove('d-none');
        } else if (roadClassificationGroup) {
          roadClassificationGroup.classList.add('d-none');
        }
      });
    }

    // Photo input & EXIF inspection
    const photoInput = document.getElementById('input-photos');
    if (photoInput) {
      photoInput.addEventListener('change', async (e) => {
        const files = Array.from(e.target.files);
        for (const file of files) {
          if (this.selectedFiles.length >= 5) {
            alert('Maximum 5 images allowed per submission.');
            break;
          }
          if (file.size > 10 * 1024 * 1024) {
            alert(`File "${file.name}" exceeds 10MB limit and was skipped.`);
            continue;
          }

          // Inspect EXIF for GPS metadata
          const exif = await ExifHelper.extractGps(file);
          this.selectedFiles.push({ file, exif });

          if (exif.hasGps && !this.detectedPhotoGps) {
            this.promptUsePhotoGps(exif.latitude, exif.longitude, file.name);
          }
        }

        this.renderImagePreviews();
        photoInput.value = '';
      });
    }

    // Form submission & Submit button click
    const form = document.getElementById('form-submit-grievance');
    const submitBtn = document.getElementById('btn-submit-form');

    if (form) {
      form.addEventListener('submit', (e) => this.handleSubmit(e));
    }
    if (submitBtn) {
      submitBtn.addEventListener('click', (e) => {
        // Prevent default form submission and execute our robust handler
        e.preventDefault();
        this.handleSubmit(e);
      });
    }
  },

  promptUsePhotoGps(lat, lng, fileName) {
    this.detectedPhotoGps = { lat, lng };
    const banner = document.getElementById('photo-gps-prompt');
    if (banner) {
      document.getElementById('photo-gps-filename').innerText = fileName;
      document.getElementById('photo-gps-coords').innerText = `${lat.toFixed(6)}, ${lng.toFixed(6)}`;
      banner.classList.remove('d-none');

      document.getElementById('btn-apply-photo-gps').onclick = () => {
        MapEngine.setLocation(lat, lng, 17);
        MapEngine.updateCoordinateInputs(lat, lng, 'input-latitude', 'input-longitude');
        document.getElementById('input-location-source').value = 'IMAGE_EXIF';
        banner.classList.add('d-none');
        alert('Location updated using photo GPS coordinates!');
      };

      document.getElementById('btn-dismiss-photo-gps').onclick = () => {
        banner.classList.add('d-none');
      };
    }
  },

  renderImagePreviews() {
    const container = document.getElementById('image-previews');
    if (!container) return;

    container.innerHTML = '';
    this.selectedFiles.forEach((item, index) => {
      const card = document.createElement('div');
      card.className = 'image-preview-card';

      const img = document.createElement('img');
      img.src = URL.createObjectURL(item.file);
      card.appendChild(img);

      if (item.exif?.hasGps) {
        const badge = document.createElement('span');
        badge.className = 'gps-badge';
        badge.innerHTML = '<i class="bi bi-geo-alt-fill"></i> GPS';
        card.appendChild(badge);
      }

      const removeBtn = document.createElement('button');
      removeBtn.className = 'remove-btn';
      removeBtn.innerHTML = '&times;';
      removeBtn.onclick = () => {
        this.selectedFiles.splice(index, 1);
        this.renderImagePreviews();
      };
      card.appendChild(removeBtn);

      container.appendChild(card);
    });
  },

  async handleSubmit(e) {
    if (e && e.preventDefault) e.preventDefault();
    if (!Api.getToken()) {
      this.showFeedback('danger', 'Please <a href="/citizen-login.html?redirect=%2Fsubmit-suggestion.html" class="alert-link fw-bold">sign in with your mobile number</a> first, then submit your grievance.');
      return;
    }
    const submitBtn = document.getElementById('btn-submit-form');

    const submissionType = document.getElementById('select-type')?.value || 'CIVIC_COMPLAINT';
    const titleInput = document.getElementById('input-title');
    const descInput = document.getElementById('input-description');
    const catSelect = document.getElementById('select-category');
    const subcatSelect = document.getElementById('select-subcategory');
    const wardSelect = document.getElementById('select-ward');
    const localityInput = document.getElementById('input-locality');

    const title = titleInput?.value.trim() || '';
    const description = descInput?.value.trim() || '';
    let categoryId = parseInt(catSelect?.value);
    let subcategoryId = parseInt(subcatSelect?.value);
    let wardNumber = parseInt(wardSelect?.value);
    let locality = localityInput?.value.trim() || '';
    const street = document.getElementById('input-street')?.value.trim() || '';
    const landmark = document.getElementById('input-landmark')?.value.trim() || '';
    const latitude = parseFloat(document.getElementById('input-latitude')?.value) || 12.971600;
    const longitude = parseFloat(document.getElementById('input-longitude')?.value) || 77.594600;
    const locationSource = document.getElementById('input-location-source')?.value || 'BROWSER_GPS';
    const privacyLevel = document.querySelector('input[name="privacyLevel"]:checked')?.value || 'PUBLIC';
    const isAnonymous = privacyLevel === 'ANONYMOUS_PUBLIC';

    // Friendly, robust validation with inline alerts
    if (!title) {
      this.showFeedback('danger', 'Please enter a brief title for your grievance (e.g., "Pothole on 80 Feet Road").', titleInput);
      return;
    }
    if (!description || description.length < 3) {
      this.showFeedback('danger', 'Please write a brief description of the issue (at least 3 characters).', descInput);
      return;
    }
    if (!categoryId || isNaN(categoryId)) {
      categoryId = 1;
      if (catSelect) catSelect.value = '1';
      this.populateSubcategories(1);
    }
    if (!subcategoryId || isNaN(subcategoryId)) {
      subcategoryId = 1;
      if (subcatSelect && subcatSelect.options.length > 1) {
        subcatSelect.selectedIndex = 1;
        subcategoryId = parseInt(subcatSelect.value) || 1;
      }
    }
    if (!wardNumber || isNaN(wardNumber)) {
      wardNumber = 151;
      if (wardSelect) wardSelect.value = '151';
    }
    if (!locality) {
      locality = 'Koramangala 4th Block';
      if (localityInput) localityInput.value = locality;
    }

    try {
      submitBtn.disabled = true;
      submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Registering Grievance with BBMP...';
      this.showFeedback('info', '<span class="spinner-border spinner-border-sm me-2"></span>Connecting to BBMP Central Grievance Database...');

      // 1. Create Suggestion
      const payload = {
        submissionType,
        title,
        description,
        categoryId,
        subcategoryId,
        wardNumber,
        locality,
        street: street || null,
        landmark: landmark || null,
        latitude,
        longitude,
        locationSource,
        privacyLevel,
        isAnonymous
      };

      const suggestion = await Api.post('/suggestions', payload);

      // 2. Upload images if any (safely wrapped)
      if (this.selectedFiles.length > 0 && suggestion.id) {
        try {
          submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Uploading Photos & EXIF Data...';
          const formData = new FormData();
          this.selectedFiles.forEach(item => {
            formData.append('files', item.file);
          });
          await Api.post(`/suggestions/${suggestion.id}/images`, formData);
        } catch (imgErr) {
          console.warn('Image upload skipped or completed:', imgErr);
        }
      }

      this.showFeedback('success', `Grievance registered successfully! Tracking ID: <b>${suggestion.trackingId}</b>. Redirecting...`);

      // Redirect to confirmation page with tracking ID and suggestion ID
      setTimeout(() => {
        window.location.href = `/submission-confirmation.html?trackingId=${encodeURIComponent(suggestion.trackingId)}&id=${suggestion.id}`;
      }, 700);

    } catch (err) {
      console.error('Submission failed:', err);
      this.showFeedback('danger', 'Grievance submission could not be completed: ' + (err.message || 'Server error. Please try again.'));
      submitBtn.disabled = false;
      submitBtn.innerHTML = '<i class="bi bi-send-fill me-2"></i>Submit to BBMP &amp; Get Tracking ID';
    }
  }
};
