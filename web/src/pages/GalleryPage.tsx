import React, { useMemo, useState } from 'react';
import { Images, X } from 'lucide-react';
import { useFest } from '../context/FestContext';
import { formatDay } from '../i18n/strings';
import { PageTopBar, StateContainer } from '../components/CommonUI';
import type { GalleryItem } from '../types/fest';

export function resolveGalleryImage(imageKey: string): string {
  if (/^https?:\/\//i.test(imageKey) || imageKey.startsWith('/')) {
    return imageKey;
  }
  switch (imageKey) {
    case 'cultural_music':
      return '/images/img_cultural_music_dance.jpg';
    case 'theatre_arts':
      return '/images/img_theatre_literary_arts.jpg';
    case 'campus_map':
      return '/images/img_bhu_campus_map.jpg';
    case 'bhu_hero':
    default:
      return '/images/img_bhu_hero_banner.jpg';
  }
}

export const GalleryPage: React.FC = () => {
  const { prefs, strings, galleryState } = useFest();
  const [selectedDay, setSelectedDay] = useState<number>(0);
  const [lightboxItem, setLightboxItem] = useState<GalleryItem | null>(null);

  const days = useMemo(() => {
    const set = new Set<number>([1, 2, 3, 4, 5]);
    galleryState.data.forEach((g) => {
      if (g.day > 0) set.add(g.day);
    });
    return Array.from(set).sort((a, b) => a - b);
  }, [galleryState.data]);

  const filtered = useMemo(() => {
    const list =
      selectedDay === 0
        ? galleryState.data
        : galleryState.data.filter((g) => g.day === selectedDay);
    return [...list].sort((a, b) => a.day - b.day || a.order - b.order);
  }, [galleryState.data, selectedDay]);

  return (
    <div className="stack-md">
      <PageTopBar title={strings.gallery_title} />

      <div className="chips-row">
        <button
          type="button"
          className={`filter-chip ${selectedDay === 0 ? 'active' : ''}`}
          onClick={() => setSelectedDay(0)}
        >
          {strings.all_days}
        </button>
        {days.map((day) => (
          <button
            key={day}
            type="button"
            className={`filter-chip ${selectedDay === day ? 'active' : ''}`}
            onClick={() => setSelectedDay(day)}
          >
            {formatDay(prefs.languageCode, day)}
          </button>
        ))}
      </div>

      <StateContainer state={galleryState} emptyMessage={strings.gallery_empty}>
        {() =>
          filtered.length === 0 ? (
            <div className="fest-card fest-card-pad empty-state">
              <Images size={26} style={{ margin: '0 auto 8px', color: 'var(--primary)' }} />
              <p style={{ margin: 0 }}>{strings.gallery_empty}</p>
            </div>
          ) : (
            <div className="gallery-grid">
              {filtered.map((item) => (
                <article
                  key={item.id}
                  className="fest-card fest-card-clickable gallery-card"
                  onClick={() => setLightboxItem(item)}
                >
                  <div className="gallery-card-media">
                    <img src={resolveGalleryImage(item.imageKey)} alt={item.title} loading="lazy" />
                    <span className="pill pill-saffron-solid gallery-day-badge">
                      {formatDay(prefs.languageCode, item.day)}
                    </span>
                  </div>
                  <div className="fest-card-pad stack-xs">
                    <div style={{ fontWeight: 700, fontSize: '0.96rem' }}>{item.title}</div>
                    {item.caption ? (
                      <div className="muted-text" style={{ fontSize: '0.84rem' }}>
                        {item.caption}
                      </div>
                    ) : null}
                  </div>
                </article>
              ))}
            </div>
          )
        }
      </StateContainer>

      {lightboxItem && (
        <div className="modal-backdrop" onClick={() => setLightboxItem(null)}>
          <div
            className="fest-card modal-card gallery-lightbox"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="row-between">
              <span className="pill pill-saffron-solid">
                {formatDay(prefs.languageCode, lightboxItem.day)}
              </span>
              <button
                type="button"
                className="icon-btn"
                aria-label="Close"
                onClick={() => setLightboxItem(null)}
              >
                <X size={20} />
              </button>
            </div>
            <img
              src={resolveGalleryImage(lightboxItem.imageKey)}
              alt={lightboxItem.title}
              style={{ width: '100%', maxHeight: '62vh', objectFit: 'cover', borderRadius: 12 }}
            />
            <div>
              <h3 style={{ margin: '0 0 4px', fontSize: '1.05rem' }}>{lightboxItem.title}</h3>
              {lightboxItem.caption ? (
                <p className="muted-text" style={{ margin: 0, fontSize: '0.88rem' }}>
                  {lightboxItem.caption}
                </p>
              ) : null}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
