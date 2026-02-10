import React from 'react';
import ReactMarkdown from 'react-markdown';
import { HiUser, HiSparkles } from 'react-icons/hi2';

interface QAMessageProps {
  type: 'user' | 'ai';
  content: string;
  imageUrls?: string[];
}

const QAMessage: React.FC<QAMessageProps> = ({ type, content, imageUrls = [] }) => {
  return (
    <div className={`qa-message qa-message--${type}`}>
      <div className="qa-message__avatar">{type === 'user' ? <HiUser /> : <HiSparkles />}</div>
      <div className="qa-message__content">
        {type === 'ai' ? (
          <div className="qa-message__markdown">
            <ReactMarkdown>{content}</ReactMarkdown>
          </div>
        ) : (
          <>
            <p>{content}</p>
            {imageUrls.length > 0 && (
              <div className="qa-message__images">
                {imageUrls.map((url, index) => (
                  <a key={`${url}-${index}`} href={url} target="_blank" rel="noreferrer" className="qa-message__image-link">
                    <img src={url} alt={`提问图片 ${index + 1}`} className="qa-message__image" loading="lazy" />
                  </a>
                ))}
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

export default QAMessage;
