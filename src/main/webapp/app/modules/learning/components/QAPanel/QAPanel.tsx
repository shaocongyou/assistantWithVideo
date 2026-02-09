import './QAPanel.scss';

import React, { useEffect, useState, useRef } from 'react';
import {
  HiChatBubbleLeftRight,
  HiArrowPath,
  HiPaperAirplane,
  HiSparkles,
  HiExclamationCircle,
  HiChatBubbleOvalLeft,
  HiCheckCircle,
} from 'react-icons/hi2';
import { getQAsByVideoId, askQuestion, VideoQADTO } from '../../api/learningApi';
import QAMessage from './QAMessage';

interface QAPanelProps {
  videoId: number | null;
  onUpdateLecture: (prompt: string) => Promise<void>;
  isUpdatingLecture?: boolean;
}

const QAPanel: React.FC<QAPanelProps> = ({ videoId, onUpdateLecture, isUpdatingLecture = false }) => {
  const [qaHistory, setQaHistory] = useState<VideoQADTO[]>([]);
  const [inputValue, setInputValue] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [isAsking, setIsAsking] = useState(false);
  const [pendingQaId, setPendingQaId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [updateSuccess, setUpdateSuccess] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLTextAreaElement>(null);
  const tempQaIdRef = useRef(-1);
  const isComposingRef = useRef(false);

  useEffect(() => {
    if (videoId) {
      setPendingQaId(null);
      loadQAHistory(videoId);
    } else {
      setQaHistory([]);
      setPendingQaId(null);
    }
  }, [videoId]);

  useEffect(() => {
    scrollToBottom();
  }, [qaHistory, isAsking]);

  useEffect(() => {
    const textarea = inputRef.current;
    if (!textarea) return;
    textarea.style.height = 'auto';
    const nextHeight = Math.min(Math.max(textarea.scrollHeight, 38), 92);
    textarea.style.height = `${nextHeight}px`;
  }, [inputValue]);

  useEffect(() => {
    if (updateSuccess) {
      const timer = setTimeout(() => setUpdateSuccess(false), 3000);
      return () => clearTimeout(timer);
    }
  }, [updateSuccess]);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  const loadQAHistory = async (id: number) => {
    setIsLoading(true);
    try {
      const data = await getQAsByVideoId(id);
      setQaHistory(data);
    } catch (err) {
      console.error('Failed to load QA history:', err);
    } finally {
      setIsLoading(false);
    }
  };

  const handleSubmit = async () => {
    if (!videoId || !inputValue.trim() || isAsking) return;

    const question = inputValue.trim();
    const tempQaId = tempQaIdRef.current--;
    const optimisticQa = {
      id: tempQaId,
      userQuestion: question,
      aiAnswer: '',
      video: {
        id: videoId,
        title: '',
      },
    } as VideoQADTO;

    setQaHistory(prev => [...prev, optimisticQa]);
    setInputValue('');
    setPendingQaId(tempQaId);
    setIsAsking(true);
    setError(null);

    try {
      const result = await askQuestion(videoId, question);
      setQaHistory(prev => prev.map(qa => (qa.id === tempQaId ? result : qa)));
      setPendingQaId(null);
    } catch (err) {
      setError('提问失败，请重试');
      setInputValue(question);
      setQaHistory(prev => prev.filter(qa => qa.id !== tempQaId));
      setPendingQaId(null);
      console.error('Failed to ask question:', err);
    } finally {
      setIsAsking(false);
    }
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLTextAreaElement>) => {
    if (isComposingRef.current) return;
    if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) {
      e.preventDefault();
      handleSubmit();
      return;
    }
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSubmit();
    }
  };

  const handleUpdateLecture = async () => {
    if (qaHistory.length === 0 || isUpdatingLecture) return;
    const prompt = '请结合我刚才的问答内容，更新讲稿，补充新的知识点';
    try {
      await onUpdateLecture(prompt);
      setUpdateSuccess(true);
    } catch (err) {
      setError('更新讲稿失败，请重试');
    }
  };

  return (
    <div className="qa-panel">
      <div className="qa-panel__header">
        <span className="qa-panel__header-title">
          <HiChatBubbleLeftRight size={18} />
          AI 学习助手
        </span>
        {qaHistory.length > 0 && (
          <button
            className={`qa-panel__update-btn ${isUpdatingLecture ? 'qa-panel__update-btn--loading' : ''}`}
            onClick={handleUpdateLecture}
            disabled={isUpdatingLecture}
          >
            {isUpdatingLecture ? (
              <>
                <HiArrowPath size={14} className="qa-panel__spin" />
                更新中...
              </>
            ) : (
              <>
                <HiArrowPath size={14} />
                更新讲稿
              </>
            )}
          </button>
        )}
      </div>

      {updateSuccess && (
        <div className="qa-panel__success-toast">
          <HiCheckCircle size={16} />
          讲稿已更新！
        </div>
      )}

      <div className="qa-panel__messages">
        {!videoId ? (
          <p className="qa-panel__placeholder">
            <HiChatBubbleOvalLeft size={32} />
            选择视频后可以开始提问
          </p>
        ) : isLoading ? (
          <p className="qa-panel__placeholder">
            <HiSparkles size={32} />
            加载中...
          </p>
        ) : qaHistory.length === 0 ? (
          <p className="qa-panel__placeholder">
            <HiChatBubbleOvalLeft size={32} />
            暂无问答记录，开始提问吧！
          </p>
        ) : (
          <>
            {qaHistory.map(qa => (
              <React.Fragment key={qa.id}>
                <QAMessage type="user" content={qa.userQuestion} />
                {qa.aiAnswer?.trim() && <QAMessage type="ai" content={qa.aiAnswer} />}
              </React.Fragment>
            ))}
          </>
        )}

        {isAsking && (
          <div className="qa-panel__loading">
            <HiSparkles size={18} />
            <span>AI 正在思考...</span>
          </div>
        )}

        {error && (
          <div className="qa-panel__error">
            <HiExclamationCircle size={16} />
            <span>{error}</span>
          </div>
        )}

        <div ref={messagesEndRef} />
      </div>

      <div className="qa-panel__input">
        <div className="qa-panel__composer">
          <textarea
            ref={inputRef}
            rows={1}
            placeholder="输入你的问题..."
            value={inputValue}
            onChange={e => setInputValue(e.target.value)}
            onKeyDown={handleKeyDown}
            onCompositionStart={() => {
              isComposingRef.current = true;
            }}
            onCompositionEnd={() => {
              isComposingRef.current = false;
            }}
            disabled={!videoId || isAsking}
          />
          <button
            className="qa-panel__send-btn"
            onClick={handleSubmit}
            disabled={!videoId || isAsking || !inputValue.trim()}
            aria-label="发送问题"
            title="发送"
          >
            <HiPaperAirplane size={16} />
            {isAsking ? '...' : '发送'}
          </button>
        </div>
        <div className="qa-panel__input-hint">Enter 发送 · Shift+Enter 换行</div>
      </div>
    </div>
  );
};

export default QAPanel;
