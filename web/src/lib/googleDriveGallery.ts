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
  day: number;
  caption: string;
  featured: boolean;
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
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'text/plain;charset=utf-8' },
    body: JSON.stringify({
      fileName: file.name,
      mimeType: file.type || 'image/jpeg',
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

export async function fetchImagesFromGoogleDrive(webAppUrl: string): Promise<DriveListImage[]> {
  const url = webAppUrl.trim();
  if (!url) {
    throw new Error('Google Drive Web App URL is not configured. Set it in Admin -> Gallery.');
  }
  const res = await fetch(url);
  const json = (await res.json()) as {
    ok?: boolean;
    error?: string;
    images?: DriveListImage[];
  };
  if (!res.ok || !json.ok) {
    throw new Error(json.error || 'Failed to fetch images from Google Drive');
  }
  return json.images || [];
}
