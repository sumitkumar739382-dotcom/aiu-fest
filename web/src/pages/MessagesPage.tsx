import React from 'react';
import { MessageSquareQuote, User } from 'lucide-react';
import { PageTopBar, SectionHeader } from '../components/CommonUI';
import { OFFICIAL_MESSAGES } from '../data/official_messages';

export const MessagesPage: React.FC = () => {
  return (
    <div className="stack-md">
      <PageTopBar title="Official Messages" />
      <SectionHeader
        title="Messages from Dignitaries"
        icon={<MessageSquareQuote size={18} />}
        trailing={`${OFFICIAL_MESSAGES.length} messages`}
      />

      <div className="stack-md">
        {OFFICIAL_MESSAGES.map((msg) => (
          <article key={msg.id} className="fest-card fest-card-pad stack-sm">
            <div className="row-center" style={{ gap: 14, alignItems: 'flex-start' }}>
              <div className="dignitary-photo-placeholder" aria-label={`${msg.name} photo placeholder`}>
                <User size={24} />
                <span>Photo</span>
              </div>
              <div style={{ flex: 1 }}>
                <h3 className="card-title" style={{ margin: 0 }}>{msg.name}</h3>
                <p className="muted-text" style={{ margin: '4px 0 0', fontWeight: 600 }}>
                  {msg.designation}
                </p>
                <p className="muted-text" style={{ margin: '2px 0 0', fontSize: '0.85rem' }}>
                  {msg.organization}
                </p>
                {msg.contactLines.length > 0 && (
                  <p className="muted-text" style={{ margin: '4px 0 0', fontSize: '0.8rem' }}>
                    {msg.contactLines.join(' • ')}
                  </p>
                )}
              </div>
            </div>
            <div className="stack-sm">
              {msg.paragraphs.map((para, idx) => (
                <p key={idx} style={{ margin: 0, lineHeight: 1.6 }}>
                  {para}
                </p>
              ))}
            </div>
          </article>
        ))}
      </div>
    </div>
  );
};
