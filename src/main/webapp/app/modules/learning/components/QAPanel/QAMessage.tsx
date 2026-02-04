import React from 'react';
import ReactMarkdown from 'react-markdown';
import { HiUser, HiSparkles } from 'react-icons/hi2';

interface QAMessageProps {
  type: 'user' | 'ai';
  content: string;
}

const QAMessage: React.FC<QAMessageProps> = ({ type, content }) => {
  return (
    <div className={`qa-message qa-message--${type}`}>
      <div className="qa-message__avatar">{type === 'user' ? <HiUser /> : <HiSparkles />}</div>
      <div className="qa-message__content">
        {type === 'ai' ? (
          <div className="qa-message__markdown">
            <ReactMarkdown>{content}</ReactMarkdown>
          </div>
        ) : (
          <p>{content}</p>
        )}
      </div>
    </div>
  );
};

export default QAMessage;
