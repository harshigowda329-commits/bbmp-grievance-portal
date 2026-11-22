/**
 * BBMP Digital Suggestion Box – Citizen Dashboard Logic
 */

const CitizenDashboard = {
  async init() {
    if (!Auth.requireRole(['CITIZEN', 'ADMIN', 'SUPER_ADMIN'])) return;

    await this.loadStatsAndSubmissions();
    await this.loadNotifications();
  },

  async loadStatsAndSubmissions() {
    try {
      const submissions = await Api.get('/citizens/submissions');

      // Calculate stats
      const total = submissions.length;
      const underReview = submissions.filter(s => s.currentStatus === 'UNDER_REVIEW' || s.currentStatus === 'SUBMITTED').length;
      const inProgress = submissions.filter(s => s.currentStatus === 'IN_PROGRESS' || s.currentStatus === 'ASSIGNED').length;
      const resolved = submissions.filter(s => s.currentStatus === 'RESOLVED').length;

      document.getElementById('stat-total-submissions').innerText = total;
      document.getElementById('stat-under-review').innerText = underReview;
      document.getElementById('stat-in-progress').innerText = inProgress;
      document.getElementById('stat-resolved').innerText = resolved;

      this.renderSubmissionsTable(submissions);
    } catch (err) {
      console.error('Failed to load dashboard:', err);
    }
  },

  renderSubmissionsTable(submissions) {
    const tbody = document.getElementById('submissions-table-body');
    const emptyState = document.getElementById('submissions-empty-state');
    if (!tbody) return;

    tbody.innerHTML = '';

    if (!submissions || submissions.length === 0) {
      if (emptyState) emptyState.classList.remove('d-none');
      return;
    }

    if (emptyState) emptyState.classList.add('d-none');

    submissions.slice(0, 10).forEach(item => {
      const tr = document.createElement('tr');

      const dateStr = new Date(item.createdAt).toLocaleDateString('en-IN', {
        day: '2-digit', month: 'short', year: 'numeric'
      });

      tr.innerHTML = `
        <td class="fw-bold text-primary">
          <a href="/track-status.html?trackingId=${item.trackingId}" class="text-decoration-none">${item.trackingId}</a>
        </td>
        <td>
          <div class="fw-semibold text-truncate" style="max-width: 260px;" title="${escapeHtml(item.title)}">${escapeHtml(item.title)}</div>
          <span class="small text-muted">${item.categoryName} &bull; ${item.locality || 'Ward ' + item.wardNumber}</span>
        </td>
        <td>
          <span class="badge-status status-${item.currentStatus}">${item.publicStatusLabel}</span>
        </td>
        <td>
          <span class="badge priority-${item.priority}">${item.priority}</span>
        </td>
        <td class="small text-muted">${dateStr}</td>
        <td>
          <a href="/track-status.html?trackingId=${item.trackingId}" class="btn btn-sm btn-bbmp-outline py-1 px-2">
            <i class="bi bi-clock-history me-1"></i>Track
          </a>
        </td>
      `;

      tbody.appendChild(tr);
    });
  },

  async loadNotifications() {
    try {
      const notifs = await Api.get('/citizens/notifications');
      const unreadCount = notifs.filter(n => !n.isRead).length;

      const badge = document.getElementById('notif-badge');
      if (badge) {
        if (unreadCount > 0) {
          badge.innerText = unreadCount;
          badge.classList.remove('d-none');
        } else {
          badge.classList.add('d-none');
        }
      }

      const listContainer = document.getElementById('notif-preview-list');
      if (listContainer) {
        listContainer.innerHTML = '';
        if (notifs.length === 0) {
          listContainer.innerHTML = '<li class="p-3 text-center text-muted small">No notifications yet.</li>';
        } else {
          notifs.slice(0, 5).forEach(n => {
            const li = document.createElement('li');
            li.className = `p-2 border-bottom ${n.isRead ? '' : 'bg-light'}`;
            li.innerHTML = `
              <div class="fw-bold small">${escapeHtml(n.title)}</div>
              <div class="small text-muted text-truncate">${escapeHtml(n.message)}</div>
            `;
            listContainer.appendChild(li);
          });
        }
      }
    } catch (err) {
      console.warn('Could not load notifications:', err);
    }
  }
};
