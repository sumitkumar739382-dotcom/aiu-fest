import React from 'react';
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
import { AboutFestivalPage, CommitteePage, RegistrationPage, RulesInfoPage } from './pages/FestivalInfoPages';
import { SettingsPage } from './pages/SettingsPage';
import { StaffAuthPage } from './pages/StaffAuthPage';
import { AdminPage } from './pages/AdminPage';

export const App: React.FC = () => {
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
            <Route path="/committee" element={<CommitteePage />} />
            <Route path="/registration" element={<RegistrationPage />} />
            <Route path="/rules-info" element={<RulesInfoPage />} />
            <Route path="/about" element={<AboutFestivalPage />} />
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
