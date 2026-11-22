/**
 * BBMP Digital Suggestion Box – Map & Geolocation Engine
 * Powered by Leaflet.js and OpenStreetMap
 */

const MapEngine = {
  mapInstance: null,
  activeMarker: null,
  defaultLat: 12.9716, // Bengaluru Central
  defaultLng: 77.5946,
  defaultZoom: 13,

  initSubmissionMap(containerId = 'leaflet-map', latInputId = 'input-latitude', lngInputId = 'input-longitude') {
    const container = document.getElementById(containerId);
    if (!container) return;

    this.mapInstance = L.map(containerId).setView([this.defaultLat, this.defaultLng], this.defaultZoom);

    // OpenStreetMap standard tile layer
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '© OpenStreetMap contributors | BBMP GIS Portal'
    }).addTo(this.mapInstance);

    // Add draggable marker
    this.activeMarker = L.marker([this.defaultLat, this.defaultLng], {
      draggable: true
    }).addTo(this.mapInstance);

    this.activeMarker.bindPopup("<b>Grievance Location</b><br>Drag pin to pinpoint the exact spot.").openPopup();
    this.updateCoordinateInputs(this.defaultLat, this.defaultLng, latInputId, lngInputId);

    // Marker drag event
    this.activeMarker.on('dragend', (e) => {
      const position = e.target.getLatLng();
      this.updateCoordinateInputs(position.lat, position.lng, latInputId, lngInputId);
    });

    // Map click event
    this.mapInstance.on('click', (e) => {
      this.activeMarker.setLatLng(e.latlng);
      this.updateCoordinateInputs(e.latlng.lat, e.latlng.lng, latInputId, lngInputId);
    });

    // Initialize "Get Current Location" button
    const btnGetLocation = document.getElementById('btn-get-current-location');
    if (btnGetLocation) {
      btnGetLocation.addEventListener('click', () => {
        this.detectCurrentLocation(latInputId, lngInputId);
      });
    }

    // Try detecting current location on first load if permitted
    this.detectCurrentLocation(latInputId, lngInputId, false);
  },

  detectCurrentLocation(latInputId, lngInputId, showErrors = true) {
    const statusSpan = document.getElementById('gps-status-text');
    if (statusSpan) statusSpan.innerHTML = '<span class="spinner-border spinner-border-sm me-1"></span>Acquiring GPS fix...';

    if (!navigator.geolocation) {
      if (showErrors) alert('Geolocation is not supported by your browser. Please select your location on the map.');
      if (statusSpan) statusSpan.innerText = 'GPS not supported';
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (position) => {
        const lat = position.coords.latitude;
        const lng = position.coords.longitude;
        const accuracy = Math.round(position.coords.accuracy);

        this.setLocation(lat, lng, 16);
        this.updateCoordinateInputs(lat, lng, latInputId, lngInputId);

        if (statusSpan) {
          statusSpan.innerHTML = `<i class="bi bi-geo-alt-fill text-success me-1"></i>Location locked (±${accuracy}m accuracy)`;
        }
      },
      (error) => {
        console.warn('Geolocation error:', error);
        if (statusSpan) {
          statusSpan.innerHTML = '<i class="bi bi-info-circle text-warning me-1"></i>GPS unavailable. Pin location on map.';
        }
        if (showErrors && error.code === error.PERMISSION_DENIED) {
          alert('Location permission was denied. You can manually adjust the pin on the map or type your address.');
        }
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 0
      }
    );
  },

  setLocation(lat, lng, zoom = 16) {
    if (!this.mapInstance || !this.activeMarker) return;
    this.mapInstance.setView([lat, lng], zoom);
    this.activeMarker.setLatLng([lat, lng]);
  },

  updateCoordinateInputs(lat, lng, latInputId, lngInputId) {
    const latInput = document.getElementById(latInputId);
    const lngInput = document.getElementById(lngInputId);
    if (latInput) latInput.value = lat.toFixed(6);
    if (lngInput) lngInput.value = lng.toFixed(6);
  },

  /**
   * Initializes multi-marker map for Officer/Admin Dashboard
   */
  initOfficialDashboardMap(containerId, suggestions) {
    const container = document.getElementById(containerId);
    if (!container || typeof L === 'undefined') return;

    if (this.officialMapInstance) {
      try {
        this.officialMapInstance.remove();
      } catch (e) {}
      this.officialMapInstance = null;
    } else if (container._leaflet_id) {
      container._leaflet_id = null;
    }

    try {
      const map = L.map(containerId).setView([this.defaultLat, this.defaultLng], 12);
      this.officialMapInstance = map;

      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '© OpenStreetMap contributors | BBMP GIS'
      }).addTo(map);

      const markers = [];

      (suggestions || []).forEach(item => {
        const lat = parseFloat(item.latitude);
        const lng = parseFloat(item.longitude);
        if (!isNaN(lat) && !isNaN(lng) && lat !== 0 && lng !== 0) {
          const markerColor = this.getStatusColor(item.currentStatus);

          const circleMarker = L.circleMarker([lat, lng], {
            radius: 8,
            fillColor: markerColor,
            color: '#FFFFFF',
            weight: 2,
            opacity: 1,
            fillOpacity: 0.9
          }).addTo(map);

          const popupContent = `
            <div style="min-width: 200px;">
              <div class="fw-bold mb-1">${escapeHtml(item.trackingId)}</div>
              <div class="small mb-1">${escapeHtml(item.title)}</div>
              <div class="badge bg-secondary mb-1">${escapeHtml(item.categoryName || '')}</div>
              <div class="small text-muted mb-2">${escapeHtml(item.locality || '')} (Ward ${item.wardNumber || 'N/A'})</div>
              <a href="/complaint-review.html?id=${item.id}" class="btn btn-sm btn-primary py-0 px-2 text-white text-decoration-none">Review Issue</a>
            </div>
          `;
          circleMarker.bindPopup(popupContent);
          markers.push(circleMarker);
        }
      });

      if (markers.length > 0) {
        const group = new L.featureGroup(markers);
        map.fitBounds(group.getBounds().pad(0.15));
      }

      setTimeout(() => {
        map.invalidateSize();
      }, 250);
    } catch (err) {
      console.warn('Leaflet map initialization skipped or failed:', err);
    }
  },

  getStatusColor(status) {
    switch (status) {
      case 'SUBMITTED': return '#64748B';
      case 'UNDER_REVIEW': return '#F59E0B';
      case 'ASSIGNED': return '#6366F1';
      case 'IN_PROGRESS': return '#2563EB';
      case 'RESOLVED': return '#10B981';
      case 'REJECTED': return '#EF4444';
      default: return '#3B82F6';
    }
  }
};

function escapeHtml(str) {
  if (!str) return '';
  return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}
