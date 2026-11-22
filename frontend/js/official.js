/**
 * BBMP Digital Suggestion Box – Official & Administrative Operations
 */

function setElemText(id, text) {
  const el = document.getElementById(id);
  if (el) el.innerText = (text !== null && text !== undefined) ? text : '0';
}

const OfficialPortal = {
  allSuggestions: [],

  async initDashboard() {
    if (!Auth.requireRole(['DEPARTMENT_OFFICER', 'ADMIN', 'SUPER_ADMIN'])) return;

    await this.loadOfficialSuggestions();
    this.bindFilters();
  },

  updateOfficialMetrics(suggestions) {
    const list = suggestions || [];
    const total = list.length;
    const submitted = list.filter(s => s.currentStatus === 'SUBMITTED').length;
    const underReview = list.filter(s => s.currentStatus === 'UNDER_REVIEW').length;
    const assigned = list.filter(s => s.currentStatus === 'ASSIGNED').length;
    const inProgress = list.filter(s => s.currentStatus === 'IN_PROGRESS').length;
    const resolved = list.filter(s => s.currentStatus === 'RESOLVED').length;
    const highPriority = list.filter(s => s.priority === 'HIGH' || s.priority === 'EMERGENCY').length;

    setElemText('metric-total', total);
    setElemText('metric-submitted', submitted);
    setElemText('metric-under-review', underReview);
    setElemText('metric-assigned', assigned);
    setElemText('metric-in-progress', inProgress);
    setElemText('metric-resolved', resolved);
    setElemText('metric-high-priority', highPriority);

    const alertBanner = document.getElementById('high-priority-alert-banner');
    if (alertBanner) {
      if (highPriority > 0) {
        setElemText('high-priority-count-text', `${highPriority} High-Priority / Emergency Issues require immediate department attention!`);
        alertBanner.classList.remove('d-none');
      } else {
        alertBanner.classList.add('d-none');
      }
    }
  },

  async loadOfficialMetrics() {
    try {
      const stats = await Api.get('/admin/dashboard');
      if (stats) {
        setElemText('metric-total', stats.totalSubmissions);
        setElemText('metric-submitted', stats.submittedCount);
        setElemText('metric-under-review', stats.underReviewCount);
        setElemText('metric-assigned', stats.assignedCount);
        setElemText('metric-in-progress', stats.inProgressCount);
        setElemText('metric-resolved', stats.resolvedCount);
        setElemText('metric-high-priority', stats.highPriorityCount);

        const alertBanner = document.getElementById('high-priority-alert-banner');
        if (alertBanner && stats.highPriorityCount > 0) {
          setElemText('high-priority-count-text', `${stats.highPriorityCount} High-Priority / Emergency Issues require immediate department attention!`);
          alertBanner.classList.remove('d-none');
        }
      }
    } catch (err) {
      console.warn('Official metrics endpoint note:', err.message);
    }
  },

  async loadOfficialSuggestions() {
    const tbody = document.getElementById('official-table-body');
    try {
      const response = await Api.get('/official/suggestions?size=50');
      this.allSuggestions = (response && response.content) ? response.content : (Array.isArray(response) ? response : []);

      this.renderTable(this.allSuggestions);
      this.updateOfficialMetrics(this.allSuggestions);

      // Optionally refresh with citywide stats if admin/super_admin
      const user = Api.getUser();
      if (user && (user.role === 'ADMIN' || user.role === 'SUPER_ADMIN')) {
        this.loadOfficialMetrics();
      }

      try {
        MapEngine.initOfficialDashboardMap('official-map', this.allSuggestions);
      } catch (mapErr) {
        console.warn('Map initialization warning:', mapErr);
      }
    } catch (err) {
      console.error('Failed to load official suggestions:', err);
      if (tbody) {
        tbody.innerHTML = `<tr><td colspan="8" class="text-center py-4 text-danger"><i class="bi bi-exclamation-triangle me-2"></i>Failed to load grievances queue (${escapeHtml(err.message)}). <a href="javascript:OfficialPortal.loadOfficialSuggestions()" class="btn btn-sm btn-outline-primary ms-2">Retry</a></td></tr>`;
      }
    }
  },

  renderTable(items) {
    const tbody = document.getElementById('official-table-body');
    if (!tbody) return;

    tbody.innerHTML = '';
    if (items.length === 0) {
      tbody.innerHTML = '<tr><td colspan="8" class="text-center py-4 text-muted">No grievances matching current filter.</td></tr>';
      return;
    }

    items.forEach(item => {
      const tr = document.createElement('tr');
      const dateStr = new Date(item.createdAt).toLocaleDateString('en-IN', {
        day: '2-digit', month: 'short', year: 'numeric'
      });

      tr.innerHTML = `
        <td class="fw-bold"><a href="/complaint-review.html?id=${item.id}" class="text-primary text-decoration-none">${item.trackingId}</a></td>
        <td>
          <div class="fw-semibold text-truncate" style="max-width: 220px;" title="${escapeHtml(item.title)}">${escapeHtml(item.title)}</div>
          <span class="small text-muted">${item.categoryName} &bull; ${item.subcategoryName}</span>
        </td>
        <td>Ward ${item.wardNumber || 'N/A'}<br><span class="small text-muted">${escapeHtml(item.locality || '')}</span></td>
        <td><span class="badge priority-${item.priority}">${item.priority}</span></td>
        <td><span class="badge-status status-${item.currentStatus}">${item.currentStatus.replace('_', ' ')}</span></td>
        <td class="small">${item.departmentName || 'Pending'}</td>
        <td class="small text-muted">${dateStr}</td>
        <td>
          <a href="/complaint-review.html?id=${item.id}" class="btn btn-sm btn-bbmp-primary py-1 px-2">
            <i class="bi bi-pencil-square me-1"></i>Review &amp; Approve
          </a>
        </td>
      `;
      tbody.appendChild(tr);
    });
  },

  bindFilters() {
    const statusFilter = document.getElementById('filter-status');
    const priorityFilter = document.getElementById('filter-priority');
    const searchInput = document.getElementById('filter-search');

    const apply = () => {
      let filtered = [...this.allSuggestions];
      const status = statusFilter?.value;
      const priority = priorityFilter?.value;
      const query = searchInput?.value.toLowerCase().trim();

      if (status) filtered = filtered.filter(s => s.currentStatus === status);
      if (priority) filtered = filtered.filter(s => s.priority === priority);
      if (query) {
        filtered = filtered.filter(s =>
          s.trackingId.toLowerCase().includes(query) ||
          s.title.toLowerCase().includes(query) ||
          (s.locality && s.locality.toLowerCase().includes(query))
        );
      }
      this.renderTable(filtered);
    };

    statusFilter?.addEventListener('change', apply);
    priorityFilter?.addEventListener('change', apply);
    searchInput?.addEventListener('input', apply);
  },

  async initReviewPage() {
    if (!Auth.requireRole(['DEPARTMENT_OFFICER', 'ADMIN', 'SUPER_ADMIN'])) return;

    const params = new URLSearchParams(window.location.search);
    let id = params.get('id');

    // If no ID is passed, load the latest grievance
    if (!id) {
      try {
        const resp = await Api.get('/official/suggestions?size=1');
        if (resp.content && resp.content.length > 0) {
          id = resp.content[0].id;
        }
      } catch (e) {}
    }

    if (!id) {
      alert('No grievance selected for review.');
      window.location.href = '/official-dashboard.html';
      return;
    }

    try {
      const data = await Api.get(`/official/suggestions/${id}`);
      this.populateReviewData(data);
      this.bindReviewActions(id, data);
    } catch (err) {
      console.error('Failed to load complaint details:', err);
      alert('Failed to load complaint details: ' + err.message);
    }
  },

  populateReviewData(data) {
    document.getElementById('review-tracking-id').innerText = data.trackingId;
    document.getElementById('review-title').innerText = data.title;
    document.getElementById('review-description').innerText = data.description;
    document.getElementById('review-category').innerText = `${data.categoryName} > ${data.subcategoryName}`;
    document.getElementById('review-department').innerText = data.departmentName;
    document.getElementById('review-status-badge').innerText = data.currentStatus.replace('_', ' ');
    document.getElementById('review-status-badge').className = `badge-status status-${data.currentStatus}`;
    document.getElementById('review-priority-badge').innerText = data.priority;
    document.getElementById('review-priority-badge').className = `badge priority-${data.priority}`;
    document.getElementById('review-location').innerText = `${data.locality || 'N/A'}, Ward ${data.wardNumber || 'N/A'}`;
    document.getElementById('review-citizen-info').innerText = data.anonymous ? 'Anonymous Citizen' : (data.citizenName || 'Registered Citizen');

    // Pre-select current status in the dropdown
    const statusSelect = document.getElementById('select-new-status');
    if (statusSelect) {
      statusSelect.value = data.currentStatus;
    }

    // Display Photos
    const photoContainer = document.getElementById('review-photos-container');
    if (photoContainer) {
      photoContainer.innerHTML = '';
      if (!data.images || data.images.length === 0) {
        photoContainer.innerHTML = '<span class="text-muted small">No photos attached.</span>';
      } else {
        data.images.forEach(img => {
          const div = document.createElement('div');
          div.className = 'me-2 mb-2 position-relative';
          div.innerHTML = `
            <a href="${img.fileUrl}" target="_blank">
              <img src="${img.fileUrl}" class="rounded border" style="width: 120px; height: 90px; object-fit: cover;" alt="Grievance photo">
            </a>
            ${img.hasExifGps ? '<span class="badge bg-success position-absolute bottom-0 start-0 m-1" style="font-size: 8px;">Photo GPS</span>' : ''}
          `;
          photoContainer.appendChild(div);
        });
      }
    }

    // Render Map
    if (data.latitude && data.longitude) {
      const mapContainer = document.getElementById('review-map');
      if (mapContainer && !mapContainer._leaflet_id) {
        const reviewMap = L.map('review-map').setView([data.latitude, data.longitude], 15);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png').addTo(reviewMap);
        L.marker([data.latitude, data.longitude]).addTo(reviewMap).bindPopup(`<b>${data.trackingId}</b><br>${escapeHtml(data.locality || '')}`).openPopup();
      }
    }

    // Render Timeline & Responses
    const timelineContainer = document.getElementById('review-timeline-container');
    if (timelineContainer && data.timeline) {
      timelineContainer.innerHTML = '';
      data.timeline.forEach(h => {
        const item = document.createElement('div');
        item.className = 'border-start border-2 border-primary ps-3 pb-3 mb-2';
        item.innerHTML = `
          <div class="fw-bold small text-primary">${h.status.replace('_', ' ')} <span class="text-muted fw-normal">by ${h.changedBy}</span></div>
          <div class="small">${escapeHtml(h.publicRemark || '')}</div>
          ${h.internalRemark ? `<div class="small text-danger bg-light p-1 rounded mt-1"><b>[Internal Remark]:</b> ${escapeHtml(h.internalRemark)}</div>` : ''}
          <div class="text-muted" style="font-size: 0.75rem;">${new Date(h.timestamp).toLocaleString('en-IN')}</div>
        `;
        timelineContainer.appendChild(item);
      });
    }
  },

  bindReviewActions(id, currentData) {
    const statusForm = document.getElementById('form-update-status');
    if (statusForm) {
      statusForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const submitBtn = statusForm.querySelector('button[type="submit"]');
        const newStatus = document.getElementById('select-new-status').value;
        const publicRemark = document.getElementById('input-public-remark').value.trim();
        const internalRemark = document.getElementById('input-internal-remark').value.trim();

        try {
          if (submitBtn) {
            submitBtn.disabled = true;
            submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Applying Status Update...';
          }

          await Api.put(`/official/suggestions/${id}/status`, {
            newStatus,
            publicRemark: publicRemark || null,
            internalRemark: internalRemark || null
          });
          alert('Status updated successfully to: ' + newStatus.replace('_', ' ') + '! Public and audit timeline recorded.');
          window.location.reload();
        } catch (err) {
          alert('Failed to update status: ' + err.message);
          if (submitBtn) {
            submitBtn.disabled = false;
            submitBtn.innerHTML = 'Apply Status Update & Notify Citizen';
          }
        }
      });
    }

    const responseForm = document.getElementById('form-add-response');
    if (responseForm) {
      responseForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const submitBtn = responseForm.querySelector('button[type="submit"]');
        const text = document.getElementById('input-response-text').value.trim();
        const isPublic = document.getElementById('check-is-public').checked;

        if (!text) return;
        try {
          if (submitBtn) {
            submitBtn.disabled = true;
            submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Posting Response...';
          }

          await Api.post(`/official/suggestions/${id}/response`, {
            responseText: text,
            isPublic: isPublic
          });
          alert('Official response recorded and dispatched to citizen.');
          window.location.reload();
        } catch (err) {
          alert('Failed to record response: ' + err.message);
          if (submitBtn) {
            submitBtn.disabled = false;
            submitBtn.innerHTML = 'Post Official Response';
          }
        }
      });
    }
  }
};
