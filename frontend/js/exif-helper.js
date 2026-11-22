/**
 * BBMP Digital Suggestion Box – Client-side EXIF GPS Extraction
 * Standalone pure JavaScript binary parser for JPEG EXIF metadata
 */

const ExifHelper = {
  /**
   * Reads an image file and extracts GPS coordinates if available.
   * @param {File} file
   * @returns {Promise<{hasGps: boolean, latitude: number|null, longitude: number|null, dateTime: string|null}>}
   */
  extractGps(file) {
    return new Promise((resolve) => {
      if (!file || !file.type.match(/^image\/(jpeg|jpg|tiff)/i)) {
        resolve({ hasGps: false, latitude: null, longitude: null });
        return;
      }

      const reader = new FileReader();
      reader.onload = function(e) {
        try {
          const buffer = e.target.result;
          const view = new DataView(buffer);

          // Check JPEG SOI marker (0xFFD8)
          if (view.getUint16(0, false) !== 0xFFD8) {
            resolve({ hasGps: false, latitude: null, longitude: null });
            return;
          }

          let offset = 2;
          const length = buffer.byteLength;

          while (offset < length) {
            if (view.getUint8(offset) !== 0xFF) break;
            const marker = view.getUint8(offset + 1);

            // APP1 marker (0xFFE1) contains EXIF
            if (marker === 0xE1) {
              const exifResult = ExifHelper.parseApp1(view, offset + 4);
              resolve(exifResult);
              return;
            } else {
              offset += 2 + view.getUint16(offset + 2, false);
            }
          }

          resolve({ hasGps: false, latitude: null, longitude: null });
        } catch (err) {
          console.warn('EXIF extraction skipped:', err);
          resolve({ hasGps: false, latitude: null, longitude: null });
        }
      };

      reader.onerror = () => resolve({ hasGps: false, latitude: null, longitude: null });
      reader.readAsArrayBuffer(file.slice(0, 128 * 1024)); // Read first 128KB where EXIF header lives
    });
  },

  parseApp1(view, offset) {
    // Check "Exif\0\0" header
    if (view.getUint32(offset, false) !== 0x45786966) {
      return { hasGps: false, latitude: null, longitude: null };
    }

    const tiffOffset = offset + 6;
    const isLittleEndian = view.getUint16(tiffOffset, false) === 0x4949; // "II" or "MM"

    const ifdOffset = view.getUint32(tiffOffset + 4, isLittleEndian);
    const firstIfd = tiffOffset + ifdOffset;

    const numEntries = view.getUint16(firstIfd, isLittleEndian);
    let gpsOffset = 0;

    for (let i = 0; i < numEntries; i++) {
      const entryOffset = firstIfd + 2 + (i * 12);
      const tag = view.getUint16(entryOffset, isLittleEndian);

      // GPSInfo tag is 0x8825
      if (tag === 0x8825) {
        gpsOffset = view.getUint32(entryOffset + 8, isLittleEndian);
        break;
      }
    }

    if (!gpsOffset) {
      return { hasGps: false, latitude: null, longitude: null };
    }

    const gpsIfd = tiffOffset + gpsOffset;
    const gpsEntries = view.getUint16(gpsIfd, isLittleEndian);

    let latRef = 'N', lonRef = 'E';
    let latCoords = null, lonCoords = null;

    for (let j = 0; j < gpsEntries; j++) {
      const entry = gpsIfd + 2 + (j * 12);
      const tag = view.getUint16(entry, isLittleEndian);

      if (tag === 1) { // GPSLatitudeRef
        latRef = String.fromCharCode(view.getUint8(entry + 8));
      } else if (tag === 2) { // GPSLatitude
        const valOffset = tiffOffset + view.getUint32(entry + 8, isLittleEndian);
        latCoords = this.readRational3(view, valOffset, isLittleEndian);
      } else if (tag === 3) { // GPSLongitudeRef
        lonRef = String.fromCharCode(view.getUint8(entry + 8));
      } else if (tag === 4) { // GPSLongitude
        const valOffset = tiffOffset + view.getUint32(entry + 8, isLittleEndian);
        lonCoords = this.readRational3(view, valOffset, isLittleEndian);
      }
    }

    if (latCoords && lonCoords) {
      let lat = latCoords[0] + (latCoords[1] / 60) + (latCoords[2] / 3600);
      let lon = lonCoords[0] + (lonCoords[1] / 60) + (lonCoords[2] / 3600);

      if (latRef === 'S') lat = -lat;
      if (lonRef === 'W') lon = -lon;

      return {
        hasGps: true,
        latitude: parseFloat(lat.toFixed(6)),
        longitude: parseFloat(lon.toFixed(6))
      };
    }

    return { hasGps: false, latitude: null, longitude: null };
  },

  readRational3(view, offset, isLittleEndian) {
    const vals = [];
    for (let i = 0; i < 3; i++) {
      const num = view.getUint32(offset + (i * 8), isLittleEndian);
      const den = view.getUint32(offset + (i * 8) + 4, isLittleEndian);
      vals.push(den === 0 ? 0 : num / den);
    }
    return vals;
  }
};
