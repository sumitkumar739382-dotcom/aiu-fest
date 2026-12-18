/**
 * Google Apps Script Web App for Kashi Yuva Mahotsav 2027 Gallery (Google Drive)
 *
 * Setup (1 minute):
 * 1. Go to https://script.google.com -> New project.
 * 2. Paste this entire file into Code.gs.
 * 3. (Optional) Set FOLDER_ID below to your Google Drive folder ID
 *    (from the URL: https://drive.google.com/drive/folders/<FOLDER_ID>).
 *    If left blank, it automatically creates/uses "Kashi_Yuva_Mahotsav_Gallery" in My Drive.
 * 4. Click Deploy -> New deployment -> Web app:
 *      - Execute as: Me
 *      - Who has access: Anyone
 * 5. Copy the Web App URL (https://script.google.com/macros/s/.../exec)
 *    and paste it into the Admin Portal -> Gallery -> Google Drive Web App URL.
 */

const FOLDER_ID = ''; // Optional: paste your Google Drive folder ID here
const DEFAULT_FOLDER_NAME = 'Kashi_Yuva_Mahotsav_Gallery';
const ADMIN_READ_KEY = ''; // Optional: set a secret key to hide Found items unless ?adminKey=... matches

function getGalleryFolder_() {
  if (FOLDER_ID && FOLDER_ID.trim()) {
    return DriveApp.getFolderById(FOLDER_ID.trim());
  }
  const existing = DriveApp.getFoldersByName(DEFAULT_FOLDER_NAME);
  if (existing.hasNext()) {
    return existing.next();
  }
  return DriveApp.createFolder(DEFAULT_FOLDER_NAME);
}

function jsonOut_(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function doGet(e) {
  try {
    const requestedCategory = (e && e.parameter && e.parameter.category)
      ? String(e.parameter.category).trim().toLowerCase()
      : '';
    const providedAdminKey = (e && e.parameter && e.parameter.adminKey)
      ? String(e.parameter.adminKey).trim()
      : '';
    const allowFoundItems = !ADMIN_READ_KEY || (providedAdminKey === ADMIN_READ_KEY);
    const folder = getGalleryFolder_();
    const files = folder.getFiles();
    const images = [];
    while (files.hasNext()) {
      const file = files.next();
      const mime = (file.getMimeType() || '').toLowerCase();
      if (!mime.startsWith('image/')) continue;

      let meta = {};
      try {
        meta = JSON.parse(file.getDescription() || '{}');
      } catch (err) {
        meta = {};
      }

      const category = String(meta.category || 'gallery').toLowerCase();
      if (requestedCategory && category !== requestedCategory) continue;
      if (category === 'lost_and_found' && String(meta.status || 'Lost').toLowerCase() === 'found' && !allowFoundItems) {
        continue;
      }

      const id = file.getId();
      images.push({
        fileId: id,
        name: file.getName(),
        imageUrl: 'https://lh3.googleusercontent.com/d/' + id,
        category: category,
        day: Number(meta.day) || 1,
        caption: meta.caption || file.getName().replace(/\.[^.]+$/, ''),
        featured: Boolean(meta.featured),
        status: meta.status || 'Lost',
        description: meta.description || '',
        contactName: meta.contactName || '',
        contactPhone: meta.contactPhone || '',
        createdAt: file.getDateCreated().toISOString(),
      });
    }
    images.sort(function (a, b) {
      if (requestedCategory === 'lost_and_found') {
        return b.createdAt.localeCompare(a.createdAt);
      }
      return (a.day - b.day) || a.createdAt.localeCompare(b.createdAt);
    });
    return jsonOut_({ ok: true, images: images });
  } catch (err) {
    return jsonOut_({ ok: false, error: String(err) });
  }
}

function doPost(e) {
  try {
    const raw = (e && e.postData && e.postData.contents) ? e.postData.contents : '{}';
    const payload = JSON.parse(raw);
    if (!payload.base64) {
      return jsonOut_({ ok: false, error: 'Missing base64 image data' });
    }

    const folder = getGalleryFolder_();
    const category = String(payload.category || 'gallery').trim().toLowerCase();
    const day = Math.min(5, Math.max(1, Number(payload.day) || 1));
    const caption = String(payload.caption || '').trim();
    const featured = Boolean(payload.featured);
    const status = String(payload.status || 'Lost').trim() || 'Lost';
    const description = String(payload.description || '').trim();
    const contactName = String(payload.contactName || '').trim();
    const contactPhone = String(payload.contactPhone || '').trim();
    const mimeType = payload.mimeType || 'image/jpeg';

    if (category === 'lost_and_found') {
      if (!description) {
        return jsonOut_({ ok: false, error: 'Description is mandatory for Lost & Found.' });
      }
      if (!contactName || !contactPhone) {
        return jsonOut_({ ok: false, error: 'Contact name and phone/details are mandatory.' });
      }
    }

    const rawName = String(payload.fileName || '');
    const extMatch = rawName.match(/\.([a-zA-Z0-9]{2,5})$/);
    const ext = extMatch
      ? extMatch[1].toLowerCase()
      : (mimeType.indexOf('png') >= 0 ? 'png' : (mimeType.indexOf('webp') >= 0 ? 'webp' : 'jpg'));
    const stamp = Utilities.formatDate(new Date(), 'Asia/Kolkata', 'yyyyMMdd_HHmmss');
    const slugSource = category === 'lost_and_found' ? description : caption;
    const slug = slugSource
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '_')
      .replace(/^_+|_+$/g, '')
      .slice(0, 40);
    const fileName = category === 'lost_and_found'
      ? ('LostFound_' + status + '_' + stamp + (slug ? '_' + slug : '') + '.' + ext)
      : (slug ? ('Day_' + day + '_' + stamp + '_' + slug + '.' + ext) : ('Day_' + day + '_' + stamp + '.' + ext));

    const bytes = Utilities.base64Decode(payload.base64);
    const blob = Utilities.newBlob(bytes, mimeType, fileName);
    const file = folder.createFile(blob);
    file.setSharing(DriveApp.Access.ANYONE_WITH_LINK, DriveApp.Permission.VIEW);
    file.setDescription(JSON.stringify({
      category: category,
      day: day,
      caption: caption,
      featured: featured,
      status: status,
      description: description,
      contactName: contactName,
      contactPhone: contactPhone,
    }));

    const fileId = file.getId();
    return jsonOut_({
      ok: true,
      fileId: fileId,
      name: file.getName(),
      imageUrl: 'https://lh3.googleusercontent.com/d/' + fileId,
      category: category,
      day: day,
      caption: caption || file.getName().replace(/\.[^.]+$/, ''),
      featured: featured,
      status: status,
      description: description,
      contactName: contactName,
      contactPhone: contactPhone,
    });
  } catch (err) {
    return jsonOut_({ ok: false, error: String(err) });
  }
}
