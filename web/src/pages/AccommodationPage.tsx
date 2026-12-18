import React from 'react';
import { Building2, Image, Navigation } from 'lucide-react';
import { PageTopBar, SectionHeader } from '../components/CommonUI';

const HOSTELS = [
  {
    id: 'broacha',
    name: 'Broacha Hostel',
    mapsUrl: 'https://www.google.com/maps/search/?api=1&query=Broacha+Hostel+Banaras+Hindu+University+Varanasi',
  },
  {
    id: 'gurtu',
    name: 'Gurtu Hostel',
    mapsUrl: 'https://www.google.com/maps/search/?api=1&query=Gurtu+Hostel+Banaras+Hindu+University+Varanasi',
  },
  {
    id: 'nursing',
    name: 'Nursing Hostel',
    mapsUrl: 'https://www.google.com/maps/search/?api=1&query=Nursing+Hostel+Banaras+Hindu+University+Varanasi',
  },
];

export const AccommodationPage: React.FC = () => {
  return (
    <div className="stack-md">
      <PageTopBar title="Accommodation" />
      <SectionHeader title="Hostel Accommodation" icon={<Building2 size={18} />} />
      <div className="grid-2">
        {HOSTELS.map((hostel, idx) => (
          <article key={hostel.id} className="fest-card fest-card-pad stack-sm">
            <div className="fest-media-placeholder" aria-label={`${hostel.name} photo placeholder`}>
              <Image size={22} />
              <span>Hostel photo placeholder</span>
            </div>
            <div style={{ fontWeight: 700, fontSize: '1.05rem' }}>
              {idx + 1}. {hostel.name}
            </div>
            <div className="muted-text" style={{ fontSize: '0.85rem' }}>
              Banaras Hindu University, Varanasi
            </div>
            <a
              href={hostel.mapsUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="btn btn-primary"
            >
              <Navigation size={16} />
              Get Directions
            </a>
          </article>
        ))}
      </div>
    </div>
  );
};
