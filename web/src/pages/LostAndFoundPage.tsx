import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { PackageSearch, Phone, RefreshCw, Upload, User, X } from 'lucide-react';
import { useFest } from '../context/FestContext';
import {
  fetchImagesFromGoogleDrive,
  getCachedDriveImages,
  getDriveThumbnailUrl,
  setCachedDriveImages,
  uploadLostAndFoundToGoogleDrive,
  type DriveListImage,
} from '../lib/googleDriveGallery';
import { PageTopBar } from '../components/CommonUI';
import { RoleGuard } from '../types/fest';

export const LostAndFoundPage: React.FC = () => {
  const { driveGalleryUrl, staffSession, showMessage } = useFest();
  const isAdmin =
    staffSession.kind === 'authenticated' &&
    RoleGuard.canAccessAdmin(staffSession.role, staffSession.staff.disabled);
  const [items, setItems] = useState<DriveListImage[]>(() => getCachedDriveImages('lost_and_found'));
  const [loading, setLoading] = useState(() => getCachedDriveImages('lost_and_found').length === 0);
  const [error, setError] = useState('');
  const [filterStatus, setFilterStatus] = useState<'All' | 'Lost' | 'Found'>('All');
  const [lightboxItem, setLightboxItem] = useState<DriveListImage | null>(null);

  const [showUpload, setShowUpload] = useState(false);
  const [status, setStatus] = useState<'Lost' | 'Found'>('Lost');
  const [file, setFile] = useState<File | null>(null);
  const [description, setDescription] = useState('');
  const [contactName, setContactName] = useState('');
  const [contactPhone, setContactPhone] = useState('');
  const [uploading, setUploading] = useState(false);
  const [formError, setFormError] = useState('');

  const loadItems = useCallback(async () => {
    if (!driveGalleryUrl.trim()) {
      setLoading(false);
      setItems([]);
      return;
    }
    if (items.length === 0) setLoading(true);
    setError('');
    try {
      const list = await fetchImagesFromGoogleDrive(driveGalleryUrl, 'lost_and_found');
      setItems(list);
    } catch (err) {
      if (items.length === 0) {
        setError((err as Error).message || 'Could not load Lost & Found items.');
      }
    } finally {
      setLoading(false);
    }
  }, [driveGalleryUrl]);

  useEffect(() => {
    void loadItems();
  }, [loadItems]);

  const filtered = useMemo(() => {
    const visible = isAdmin
      ? items
      : items.filter((it) => (it.status || 'Lost').toLowerCase() !== 'found');
    if (!isAdmin || filterStatus === 'All') return visible;
    return visible.filter((it) => (it.status || 'Lost').toLowerCase() === filterStatus.toLowerCase());
  }, [items, filterStatus, isAdmin]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError('');
    if (!file) {
      setFormError('Please select a photo.');
      return;
    }
    if (!description.trim()) {
      setFormError('Description is mandatory.');
      return;
    }
    if (!contactName.trim() || !contactPhone.trim()) {
      setFormError('Contact person name and phone/details are mandatory.');
      return;
    }
    setUploading(true);
    try {
      const created = await uploadLostAndFoundToGoogleDrive(driveGalleryUrl, file, {
        status,
        description,
        contactName,
        contactPhone,
      });
      if (isAdmin || (created.status || 'Lost').toLowerCase() !== 'found') {
        setItems((prev) => {
          const next = [created, ...prev];
          setCachedDriveImages('lost_and_found', next);
          return next;
        });
      }
      setShowUpload(false);
      setFile(null);
      setDescription('');
      setContactName('');
      setContactPhone('');
      showMessage(
        !isAdmin && status === 'Found'
          ? 'Found item reported! Only festival admins can view found items for verification.'
          : 'Uploaded to Lost & Found',
      );
    } catch (err) {
      setFormError((err as Error).message || 'Upload failed');
    } finally {
      setUploading(false);
    }
  };

  return (
    <div className="stack-md">
      <div className="row-between" style={{ flexWrap: 'wrap', gap: 10 }}>
        <PageTopBar title="Lost & Found" />
        <div className="row-center" style={{ gap: 8 }}>
          <button type="button" className="btn btn-outline" onClick={() => void loadItems()} disabled={loading}>
            <RefreshCw size={15} />
            Refresh
          </button>
          <button type="button" className="btn btn-primary" onClick={() => setShowUpload(true)}>
            <Upload size={16} />
            Report / Upload Photo
          </button>
        </div>
      </div>

      {isAdmin && (
        <div className="chips-row">
          {(['All', 'Lost', 'Found'] as const).map((tab) => (
            <button
              key={tab}
              type="button"
              className={`filter-chip ${filterStatus === tab ? 'active' : ''}`}
              onClick={() => setFilterStatus(tab)}
            >
              {tab}
            </button>
          ))}
        </div>
      )}

      {loading ? (
        <div className="fest-card fest-card-pad empty-state">Loading Lost &amp; Found items…</div>
      ) : error ? (
        <div className="fest-card fest-card-alert fest-card-pad">{error}</div>
      ) : filtered.length === 0 ? (
        <div className="fest-card fest-card-pad empty-state">
          <PackageSearch size={28} style={{ margin: '0 auto 8px', color: 'var(--primary)' }} />
          <p style={{ margin: 0 }}>No Lost &amp; Found items reported yet. Tap &ldquo;Report / Upload Photo&rdquo; to post one.</p>
        </div>
      ) : (
        <div className="gallery-grid">
          {filtered.map((item) => {
            const isFound = (item.status || 'Lost').toLowerCase() === 'found';
            return (
              <article
                key={item.fileId}
                className="fest-card fest-card-clickable gallery-card"
                onClick={() => setLightboxItem(item)}
              >
                <div className="gallery-card-media">
                  <img src={getDriveThumbnailUrl(item.imageUrl, 800)} alt={item.description || item.name} loading="lazy" />
                  <span
                    className={`pill gallery-day-badge ${isFound ? 'pill-saffron-solid' : 'pill-alert'}`}
                  >
                    {item.status || 'Lost'}
                  </span>
                </div>
                <div className="fest-card-pad stack-xs">
                  <div style={{ fontWeight: 700, fontSize: '0.95rem' }}>
                    {item.description || item.caption || item.name}
                  </div>
                  {(item.contactName || item.contactPhone) && (
                    <div className="muted-text" style={{ fontSize: '0.84rem', display: 'grid', gap: 2 }}>
                      {item.contactName && (
                        <span className="row-center" style={{ gap: 6 }}>
                          <User size={13} />
                          {item.contactName}
                        </span>
                      )}
                      {item.contactPhone && (
                        <a
                          href={`tel:${item.contactPhone}`}
                          onClick={(e) => e.stopPropagation()}
                          className="row-center"
                          style={{ gap: 6, color: 'var(--primary)', fontWeight: 600 }}
                        >
                          <Phone size={13} />
                          {item.contactPhone}
                        </a>
                      )}
                    </div>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}

      {lightboxItem && (
        <div className="modal-backdrop" onClick={() => setLightboxItem(null)}>
          <div className="fest-card modal-card gallery-lightbox" onClick={(e) => e.stopPropagation()}>
            <div className="row-between">
              <span className="pill pill-saffron-solid">{lightboxItem.status || 'Lost'}</span>
              <button type="button" className="icon-btn" aria-label="Close" onClick={() => setLightboxItem(null)}>
                <X size={20} />
              </button>
            </div>
            <img
              src={lightboxItem.imageUrl}
              alt={lightboxItem.description || lightboxItem.name}
              style={{ width: '100%', maxHeight: '60vh', objectFit: 'cover', borderRadius: 12 }}
            />
            <div className="stack-xs">
              <div style={{ fontWeight: 700, fontSize: '1.02rem' }}>
                {lightboxItem.description || lightboxItem.caption}
              </div>
              {lightboxItem.contactName && (
                <div className="muted-text" style={{ fontSize: '0.88rem' }}>
                  Contact: {lightboxItem.contactName}
                </div>
              )}
              {lightboxItem.contactPhone && (
                <a href={`tel:${lightboxItem.contactPhone}`} className="btn btn-primary" style={{ alignSelf: 'flex-start' }}>
                  <Phone size={15} />
                  Call {lightboxItem.contactPhone}
                </a>
              )}
            </div>
          </div>
        </div>
      )}

      {showUpload && (
        <div className="modal-backdrop" onClick={() => setShowUpload(false)}>
          <form className="modal-panel" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
            <h3 style={{ margin: 0 }}>Report Lost &amp; Found Item</h3>
            <div>
              <label className="field-label">Status *</label>
              <div className="chips-row">
                {(['Lost', 'Found'] as const).map((s) => (
                  <button
                    key={s}
                    type="button"
                    className={`filter-chip ${status === s ? 'active' : ''}`}
                    onClick={() => setStatus(s)}
                  >
                    {s}
                  </button>
                ))}
              </div>
            </div>
            <div>
              <label className="field-label">Upload Photo *</label>
              <input
                type="file"
                accept="image/*"
                className="input-field"
                onChange={(e) => setFile(e.target.files?.[0] || null)}
                required
              />
            </div>
            <div>
              <label className="field-label">Description (Mandatory) *</label>
              <textarea
                className="input-field"
                rows={3}
                placeholder="Describe the item, where it was lost/found, colour, etc."
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                required
              />
            </div>
            <div>
              <label className="field-label">Contact Person Name (Mandatory) *</label>
              <input
                className="input-field"
                placeholder="Your full name"
                value={contactName}
                onChange={(e) => setContactName(e.target.value)}
                required
              />
            </div>
            <div>
              <label className="field-label">Contact Phone / Details (Mandatory) *</label>
              <input
                className="input-field"
                placeholder="Phone number or hostel/desk details"
                value={contactPhone}
                onChange={(e) => setContactPhone(e.target.value)}
                required
              />
            </div>
            {formError && (
              <div style={{ color: 'var(--alert-crimson)', fontSize: '0.84rem' }}>{formError}</div>
            )}
            <div className="row-between">
              <button type="button" className="btn btn-outline" onClick={() => setShowUpload(false)}>
                Cancel
              </button>
              <button
                type="submit"
                className="btn btn-primary"
                disabled={uploading || !file || !description.trim() || !contactName.trim() || !contactPhone.trim()}
              >
                {uploading ? 'Uploading to Drive…' : 'Upload Photo'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
