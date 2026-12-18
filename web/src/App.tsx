import React, { useEffect, useState } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { FestProvider } from './context/FestContext';
import { MainLayout } from './components/CommonUI';
import { HomePage } from './pages/HomePage';
import { EventsPage } from './pages/EventsPage';
import { EventDetailPage } from './pages/EventDetailPage';
import { VenuesPage } from './pages/VenuesPage';
import { VenueDetailPage } from './pages/VenueDetailPage';
import { NoticesPage } from './pages/NoticesPage';
import { NoticeDetailPage } from './pages/NoticeDetailPage';
import { HelpPage } from './pages/HelpPage';
import { GalleryPage } from './pages/GalleryPage';
import { LostAndFoundPage } from './pages/LostAndFoundPage';
import { AboutFestivalPage, CommitteePage, RulesInfoPage } from './pages/FestivalInfoPages';
import { AccommodationPage } from './pages/AccommodationPage';
import { MessagesPage } from './pages/MessagesPage';
import { SettingsPage } from './pages/SettingsPage';
import { StaffAuthPage } from './pages/StaffAuthPage';
import { AdminPage } from './pages/AdminPage';

export const App: React.FC = () => {
  const [showSplash, setShowSplash] = useState(true);

  useEffect(() => {
    const timer = window.setTimeout(() => setShowSplash(false), 1000);
    return () => window.clearTimeout(timer);
  }, []);

  if (showSplash) {
    return (
      <div className="splash-overlay" role="status" aria-label="Loading Kashi Yuva Mahotsav 2027">
        <img
          src="/images/official_header_home.webp"
          alt="AIU 40th Inter-University North Central Zone Youth Festival 2026-27"
          className="splash-poster-img"
        />
      </div>
    );
  }

  return (
    <BrowserRouter>
      <FestProvider>
        <MainLayout>
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/events" element={<EventsPage />} />
            <Route path="/events/:eventId" element={<EventDetailPage />} />
            <Route path="/venues" element={<VenuesPage />} />
            <Route path="/venues/:venueId" element={<VenueDetailPage />} />
            <Route path="/notices" element={<NoticesPage />} />
            <Route path="/notices/:noticeId" element={<NoticeDetailPage />} />
            <Route path="/help" element={<HelpPage />} />
            <Route path="/gallery" element={<GalleryPage />} />
            <Route path="/lost-and-found" element={<LostAndFoundPage />} />
            <Route path="/committee" element={<CommitteePage />} />
            <Route path="/accommodation" element={<AccommodationPage />} />
            <Route path="/rules-info" element={<RulesInfoPage />} />
            <Route path="/about" element={<AboutFestivalPage />} />
            <Route path="/messages" element={<MessagesPage />} />
            <Route path="/settings" element={<SettingsPage />} />
            <Route path="/staff-login" element={<StaffAuthPage />} />
            <Route path="/admin" element={<AdminPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </MainLayout>
      </FestProvider>
    </BrowserRouter>
  );
};

export default App;
