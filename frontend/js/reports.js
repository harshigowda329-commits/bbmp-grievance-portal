/**
 * BBMP Digital Suggestion Box – Executive Reports & Analytics Visualizations
 * Powered by Chart.js
 */

const ReportsHandler = {
  async init() {
    if (!Auth.requireRole(['ADMIN', 'SUPER_ADMIN'])) return;

    await this.loadReportsData();
    this.bindExport();
  },

  async loadReportsData() {
    try {
      const stats = await Api.get('/admin/reports');

      this.renderCategoryChart(stats.categoryWiseCount || {});
      this.renderDepartmentChart(stats.departmentWiseCount || {});
      this.renderStatusChart(stats);
      this.renderWardChart(stats.wardWiseCount || {});
    } catch (err) {
      console.error('Failed to load reports:', err);
    }
  },

  renderCategoryChart(categoryData) {
    const ctx = document.getElementById('chart-category');
    if (!ctx) return;

    const labels = Object.keys(categoryData);
    const data = Object.values(categoryData);

    new Chart(ctx, {
      type: 'doughnut',
      data: {
        labels: labels,
        datasets: [{
          data: data,
          backgroundColor: ['#0B2545', '#006B38', '#F59E0B', '#3B82F6', '#EF4444', '#8B5CF6']
        }]
      },
      options: {
        responsive: true,
        plugins: {
          legend: { position: 'bottom' }
        }
      }
    });
  },

  renderDepartmentChart(deptData) {
    const ctx = document.getElementById('chart-department');
    if (!ctx) return;

    const labels = Object.keys(deptData);
    const data = Object.values(deptData);

    new Chart(ctx, {
      type: 'bar',
      data: {
        labels: labels,
        datasets: [{
          label: 'Assigned Submissions',
          data: data,
          backgroundColor: '#133C55'
        }]
      },
      options: {
        responsive: true,
        scales: {
          y: { beginAtZero: true }
        }
      }
    });
  },

  renderStatusChart(stats) {
    const ctx = document.getElementById('chart-status');
    if (!ctx) return;

    new Chart(ctx, {
      type: 'pie',
      data: {
        labels: ['Submitted', 'Under Review', 'Assigned', 'In Progress', 'Resolved', 'Rejected'],
        datasets: [{
          data: [
            stats.submittedCount || 0,
            stats.underReviewCount || 0,
            stats.assignedCount || 0,
            stats.inProgressCount || 0,
            stats.resolvedCount || 0,
            stats.rejectedCount || 0
          ],
          backgroundColor: ['#94A3B8', '#F59E0B', '#6366F1', '#3B82F6', '#10B981', '#EF4444']
        }]
      },
      options: {
        responsive: true,
        plugins: {
          legend: { position: 'bottom' }
        }
      }
    });
  },

  renderWardChart(wardData) {
    const ctx = document.getElementById('chart-ward');
    if (!ctx) return;

    const labels = Object.keys(wardData);
    const data = Object.values(wardData);

    new Chart(ctx, {
      type: 'bar',
      data: {
        labels: labels,
        datasets: [{
          label: 'Grievances by Ward',
          data: data,
          backgroundColor: '#006B38'
        }]
      },
      options: {
        responsive: true,
        scales: {
          y: { beginAtZero: true }
        }
      }
    });
  },

  bindExport() {
    const btnCsv = document.getElementById('btn-export-csv');
    if (btnCsv) {
      btnCsv.addEventListener('click', async () => {
        try {
          btnCsv.disabled = true;
          btnCsv.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>Downloading CSV...';

          const blob = await Api.get('/admin/reports/export-csv');
          const url = window.URL.createObjectURL(blob);
          const a = document.createElement('a');
          a.href = url;
          a.download = `BBMP_Grievances_Report_${new Date().toISOString().slice(0, 10)}.csv`;
          document.body.appendChild(a);
          a.click();
          a.remove();
        } catch (err) {
          alert('Export failed: ' + err.message);
        } finally {
          btnCsv.disabled = false;
          btnCsv.innerHTML = '<i class="bi bi-file-earmark-spreadsheet me-2"></i>Export to CSV';
        }
      });
    }

    const btnPrint = document.getElementById('btn-print-report');
    if (btnPrint) {
      btnPrint.addEventListener('click', () => {
        window.print();
      });
    }
  }
};
