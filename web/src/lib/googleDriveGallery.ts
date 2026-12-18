export interface DriveUploadResult {
  fileId: string;
  imageUrl: string;
  name: string;
  day: number;
  caption: string;
  featured: boolean;
}

export interface DriveListImage {
  fileId: string;
  name: string;
  imageUrl: string;
  category?: string;
  day: number;
  caption: string;
  featured: boolean;
  status?: string;
  description?: string;
  contactName?: string;
  contactPhone?: string;
  createdAt?: string;
}

function readFileAsBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = String(reader.result || '');
      const comma = result.indexOf(',');
      resolve(comma >= 0 ? result.slice(comma + 1) : result);
    };
    reader.onerror = () => reject(reader.error || new Error('Failed to read image file'));
    reader.readAsDataURL(file);
  });
}

export function formatDayWiseFileName(originalName: string, mimeType: string, day: number, caption: string): string {
  const safeDay = Math.min(5, Math.max(1, day || 1));
  const extMatch = originalName.match(/\.([a-zA-Z0-9]{2,5})$/);
  const ext = extMatch
    ? extMatch[1].toLowerCase()
    : mimeType.includes('png')
      ? 'png'
      : mimeType.includes('webp')
        ? 'webp'
        : 'jpg';
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  const stamp = `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}_${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}`;
  const slug = caption
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '')
    .slice(0, 40);
  return slug ? `Day_${safeDay}_${stamp}_${slug}.${ext}` : `Day_${safeDay}_${stamp}.${ext}`;
}

export async function uploadImageToGoogleDrive(
  webAppUrl: string,
  file: File,
  opts: { day: number; caption: string; featured: boolean },
): Promise<DriveUploadResult> {
  const url = webAppUrl.trim();
  if (!url) {
    throw new Error('Google Drive Web App URL is not configured. Set it in Admin -> Gallery.');
  }
  const base64 = await readFileAsBase64(file);
  const mimeType = file.type || 'image/jpeg';
  const dayWiseName = formatDayWiseFileName(file.name, mimeType, opts.day, opts.caption);
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'text/plain;charset=utf-8' },
    body: JSON.stringify({
      fileName: dayWiseName,
      mimeType,
      base64,
      day: opts.day,
      caption: opts.caption,
      featured: opts.featured,
    }),
  });
  const json = (await res.json()) as {
    ok?: boolean;
    error?: string;
    fileId?: string;
    imageUrl?: string;
    name?: string;
    day?: number;
    caption?: string;
    featured?: boolean;
  };
  if (!res.ok || !json.ok || !json.imageUrl || !json.fileId) {
    throw new Error(json.error || 'Google Drive upload failed');
  }
  return {
    fileId: json.fileId,
    imageUrl: json.imageUrl,
    name: json.name || file.name,
    day: json.day || opts.day,
    caption: json.caption || opts.caption,
    featured: Boolean(json.featured ?? opts.featured),
  };
}

export function getDriveThumbnailUrl(urlOrPath: string, width = 800): string {
  const m = urlOrPath.match(/lh3\.googleusercontent\.com\/d\/([a-zA-Z0-9_-]+)/);
  if (m && m[1]) {
    return `https://drive.google.com/thumbnail?id=${m[1]}&sz=w${width}`;
  }
  return urlOrPath;
}

export function getCachedDriveImages(category: 'gallery' | 'lost_and_found'): DriveListImage[] {
  try {
    const raw = window.localStorage.getItem(`kashi_drive_cache_${category}`);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as DriveListImage[]) : [];
  } catch {
    return [];
  }
}

export function setCachedDriveImages(category: 'gallery' | 'lost_and_found', images: DriveListImage[]): void {
  try {
    window.localStorage.setItem(`kashi_drive_cache_${category}`, JSON.stringify(images));
  } catch {
    // Ignore storage quota errors
  }
}

export async function fetchImagesFromGoogleDrive(
  webAppUrl: string,
  category?: 'gallery' | 'lost_and_found',
): Promise<DriveListImage[]> {
  const url = webAppUrl.trim();
  if (!url) {
    throw new Error('Google Drive Web App URL is not configured. Set it in Admin -> Gallery.');
  }
  const targetUrl = category
    ? `${url}${url.includes('?') ? '&' : '?'}category=${encodeURIComponent(category)}`
    : url;
  const res = await fetch(targetUrl);
  const json = (await res.json()) as {
    ok?: boolean;
    error?: string;
    images?: DriveListImage[];
  };
  if (!res.ok || !json.ok) {
    throw new Error(json.error || 'Failed to fetch images from Google Drive');
  }
  const list = json.images || [];
  const filtered = category
    ? list.filter((item) => (item.category || 'gallery').toLowerCase() === category)
    : list;
  if (category) {
    setCachedDriveImages(category, filtered);
  }
  return filtered;
}

export async function uploadLostAndFoundToGoogleDrive(
  webAppUrl: string,
  file: File,
  opts: { status: 'Lost' | 'Found'; description: string; contactName: string; contactPhone: string },
): Promise<DriveListImage> {
  const url = webAppUrl.trim();
  if (!url) {
    throw new Error('Google Drive Web App URL is not configured.');
  }
  const description = opts.description.trim();
  const contactName = opts.contactName.trim();
  const contactPhone = opts.contactPhone.trim();
  if (!description) throw new Error('Description is mandatory.');
  if (!contactName || !contactPhone) throw new Error('Contact name and phone/details are mandatory.');

  const base64 = await readFileAsBase64(file);
  const mimeType = file.type || 'image/jpeg';
  const extMatch = file.name.match(/\.([a-zA-Z0-9]{2,5})$/);
  const ext = extMatch ? extMatch[1].toLowerCase() : 'jpg';
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  const stamp = `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}_${pad(now.getHours())}${pad(now.getMinutes())}${pad(now.getSeconds())}`;
  const slug = description.toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_+|_+$/g, '').slice(0, 40);
  const fileName = `LostFound_${opts.status}_${stamp}${slug ? `_${slug}` : ''}.${ext}`;

  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'text/plain;charset=utf-8' },
    body: JSON.stringify({
      category: 'lost_and_found',
      fileName,
      mimeType,
      base64,
      status: opts.status,
      description,
      contactName,
      contactPhone,
      caption: description,
    }),
  });
  const json = (await res.json()) as { ok?: boolean; error?: string } & Partial<DriveListImage>;
  if (!res.ok || !json.ok || !json.imageUrl || !json.fileId) {
    throw new Error(json.error || 'Upload failed');
  }
  return {
    fileId: json.fileId,
    name: json.name || fileName,
    imageUrl: json.imageUrl,
    category: 'lost_and_found',
    day: 1,
    caption: description,
    featured: false,
    status: json.status || opts.status,
    description: json.description || description,
    contactName: json.contactName || contactName,
    contactPhone: json.contactPhone || contactPhone,
    createdAt: new Date().toISOString(),
  };
}
