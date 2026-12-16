import React from 'react';
import { useNavigate } from 'react-router-dom';
import { Compass, Flag, MapPin, Navigation, QrCode, Users } from 'lucide-react';
import { useFest } from '../context/FestContext';
import { formatCapacity } from '../i18n/strings';
import { officialContent } from '../lib/officialContent';
import { BhuCampusMap, LiveStatusBadge, SectionHeader, StateContainer } from '../components/CommonUI';

export const VenuesPage: React.FC = () => {
  const navigate = useNavigate();
  const { prefs, strings, venuesState } = useFest();

  return (
    <div className="stack-md">
      <StateContainer state={venuesState} emptyMessage={strings.venues_publish_soon}>
        {(venues) => (
          <>
            <section className="stack-sm">
              <SectionHeader title={strings.campus_map_title} icon={<Compass size={18} />} />
              <BhuCampusMap
                focusedVenue={null}
                allVenues={venues}
                onSelectVenue={(v) => navigate(`/venues/${v.id}`)}
                showVenueChips={venues.length > 0}
              />
            </section>

            <section className="stack-sm">
              <SectionHeader
                title={strings.all_venues_heading}
                icon={<MapPin size={18} />}
                trailing={`${venues.length}`}
              />
              <div className="stack-sm">
                {venues.map((v) => (
                  <article
                    key={v.id}
                    className="fest-card fest-card-clickable fest-card-pad stack-sm"
                    onClick={() => navigate(`/venues/${v.id}`)}
                  >
                    <div className="row-between">
                      <h3 style={{ margin: 0, fontSize: '1.05rem', fontWeight: 700 }}>{v.name}</h3>
                      {v.liveStatus ? (
                        <LiveStatusBadge status={v.liveStatus} />
                      ) : v.qrOnBrochure ? (
                        <span className="pill pill-secondary">
                          <QrCode size={13} />
                          {strings.brochure_qr_badge}
                        </span>
                      ) : null}
                    </div>
                    <p className="muted-text" style={{ margin: 0, fontSize: '0.88rem' }}>
                      {v.description || `Location & capacity details: ${strings.to_be_announced}`}
                    </p>
                    {(v.capacity > 0 || v.facilities.length > 0) && (
                      <div className="row-center muted-text" style={{ fontSize: '0.82rem', flexWrap: 'wrap' }}>
                        {v.capacity > 0 && (
                          <span className="row-center" style={{ color: 'var(--text)' }}>
                            <Users size={14} style={{ color: 'var(--primary)' }} />
                            {formatCapacity(prefs.languageCode, v.capacity)}
                          </span>
                        )}
                        {v.facilities.length > 0 && <span>{v.facilities.slice(0, 3).join(' • ')}</span>}
                      </div>
                    )}
                  </article>
                ))}
              </div>
            </section>

            {officialContent.gates.length > 0 && (
              <section className="fest-card fest-card-pad stack-sm">
                <SectionHeader
                  title={strings.campus_gates_heading}
                  icon={<Flag size={18} />}
                  trailing={`${officialContent.gates.length}`}
                />
                <ul style={{ margin: 0, paddingLeft: 20, display: 'grid', gap: 4 }}>
                  {officialContent.gates.map((g) => (
                    <li key={g}>{g}</li>
                  ))}
                </ul>
              </section>
            )}

            {officialContent.howToReach.options.length > 0 && (
              <section className="fest-card fest-card-pad stack-sm">
                <SectionHeader title={strings.travel_routes_heading} icon={<Navigation size={18} />} />
                {officialContent.howToReach.mainEntry && (
                  <div style={{ color: 'var(--primary)', fontWeight: 700, fontSize: '0.9rem' }}>
                    Main Entry Gate: {officialContent.howToReach.mainEntry}
                  </div>
                )}
                <div className="stack-sm">
                  {officialContent.howToReach.options.map((opt) => (
                    <div key={opt.from}>
                      <div style={{ fontWeight: 700, fontSize: '0.95rem' }}>
                        {opt.from} (~{opt.distanceKm} km)
                      </div>
                      <div className="muted-text" style={{ fontSize: '0.84rem' }}>
                        Via {opt.via.join(' → ')}
                      </div>
                    </div>
                  ))}
                </div>
              </section>
            )}
          </>
        )}
      </StateContainer>
    </div>
  );
};
