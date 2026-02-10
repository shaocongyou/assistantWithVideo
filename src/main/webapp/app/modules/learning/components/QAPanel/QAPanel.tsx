import './QAPanel.scss';

import React, { useEffect, useState, useRef } from 'react';
import {
  HiChatBubbleLeftRight,
  HiArrowPath,
  HiPaperAirplane,
  HiPaperClip,
  HiPhoto,
  HiSparkles,
  HiExclamationCircle,
  HiChatBubbleOvalLeft,
  HiCheckCircle,
  HiXMark,
} from 'react-icons/hi2';
import { getQAsByVideoId, askQuestion, uploadQaImage, VideoQADTO } from '../../api/learningApi';
import QAMessage from './QAMessage';

interface QAPanelProps {
  videoId: number | null;
  onUpdateLecture: (prompt: string) => Promise<void>;
  isUpdatingLecture?: boolean;
}

interface PendingImage {
  id: string;
  file: File;
  previewUrl: string;
}

type QAHistoryItem = VideoQADTO & {
  imageUrls?: string[];
};

const QAPanel: React.FC<QAPanelProps> = ({ videoId, onUpdateLecture, isUpdatingLecture = false }) => {
  const [qaHistory, setQaHistory] = useState<QAHistoryItem[]>([]);
  const [inputValue, setInputValue] = useState('');
  const [pendingImages, setPendingImages] = useState<PendingImage[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const [isAsking, setIsAsking] = useState(false);
  const [isUploadingImages, setIsUploadingImages] = useState(false);
  const [pendingQaId, setPendingQaId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [updateSuccess, setUpdateSuccess] = useState(false);
  const messagesEndRef = useRef<HTMLDivElement>(null);
  const inputRef = useRef<HTMLTextAreaElement>(null);
  const imageInputRef = useRef<HTMLInputElement>(null);
  const pendingImagesRef = useRef<PendingImage[]>([]);
  const tempQaIdRef = useRef(-1);
  const isComposingRef = useRef(false);

  useEffect(() => {
    if (videoId) {
      setPendingQaId(null);
      loadQAHistory(videoId);
    } else {
      setQaHistory([]);
      setPendingQaId(null);
      setPendingImages(prev => {
        prev.forEach(item => URL.revokeObjectURL(item.previewUrl));
        return [];
      });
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

  useEffect(() => {
    pendingImagesRef.current = pendingImages;
  }, [pendingImages]);

  useEffect(
    () => () => {
      pendingImagesRef.current.forEach(item => URL.revokeObjectURL(item.previewUrl));
    },
    [],
  );

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  const loadQAHistory = async (id: number) => {
    setIsLoading(true);
    try {
      const data = await getQAsByVideoId(id);
      setQaHistory(data.map(item => ({ ...item, imageUrls: item.imageUrls ?? [] })));
    } catch (err) {
      console.error('Failed to load QA history:', err);
    } finally {
      setIsLoading(false);
    }
  };

  const handleSubmit = async () => {
    if (!videoId || isAsking) return;

    const questionText = inputValue.trim();
    if (!questionText && pendingImages.length === 0) return;

    const question = questionText || '请结合图片内容回答。';
    const submittingImages = [...pendingImages];
    const tempQaId = tempQaIdRef.current--;
    const optimisticQa: QAHistoryItem = {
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
    setPendingImages(prev => {
      prev.forEach(item => URL.revokeObjectURL(item.previewUrl));
      return [];
    });
    setPendingQaId(tempQaId);
    setIsAsking(true);
    setError(null);

    try {
      setIsUploadingImages(true);
      const imageUrls = await Promise.all(submittingImages.map(image => uploadQaImage(videoId, image.file)));
      setIsUploadingImages(false);
      if (imageUrls.length > 0) {
        setQaHistory(prev => prev.map(qa => (qa.id === tempQaId ? { ...qa, imageUrls } : qa)));
      }

      const result = await askQuestion(videoId, question, imageUrls);
      const persistedImageUrls = result.imageUrls && result.imageUrls.length > 0 ? result.imageUrls : imageUrls;
      setQaHistory(prev => prev.map(qa => (qa.id === tempQaId ? { ...result, imageUrls: persistedImageUrls } : qa)));
      setPendingQaId(null);
    } catch (err) {
      setError('提问失败，请重试');
      setInputValue(questionText);
      if (submittingImages.length > 0) {
        setPendingImages(
          submittingImages.map(fileItem => ({
            id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
            file: fileItem.file,
            previewUrl: URL.createObjectURL(fileItem.file),
          })),
        );
      }
      setQaHistory(prev => prev.filter(qa => qa.id !== tempQaId));
      setPendingQaId(null);
      console.error('Failed to ask question:', err);
    } finally {
      setIsUploadingImages(false);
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
    const prompt = '请结合我刚才的问答内容（尤其是我上传的图片）更新讲稿，直接插入原图，不要复现，并明确写出图片关联补充';
    try {
      await onUpdateLecture(prompt);
      setUpdateSuccess(true);
    } catch (err) {
      setError('更新讲稿失败，请重试');
    }
  };

  const appendImages = (files: File[]) => {
    if (files.length === 0) return;

    const remainingCount = Math.max(0, 4 - pendingImages.length);
    if (remainingCount <= 0) {
      setError('最多可上传 4 张图片');
      return;
    }

    const validFiles = files
      .filter(file => file.type.startsWith('image/'))
      .filter(file => file.size <= 10 * 1024 * 1024)
      .slice(0, remainingCount);

    if (validFiles.length < files.length) {
      setError('仅支持图片文件，且单张不超过 10MB（最多 4 张）');
    } else {
      setError(null);
    }

    const mapped = validFiles.map(file => ({
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
      file,
      previewUrl: URL.createObjectURL(file),
    }));
    setPendingImages(prev => [...prev, ...mapped]);
  };

  const handleSelectImages = (e: React.ChangeEvent<HTMLInputElement>) => {
    const files = Array.from(e.target.files || []);
    appendImages(files);
    e.target.value = '';
  };

  const handlePaste = (e: React.ClipboardEvent<HTMLTextAreaElement>) => {
    const items = Array.from(e.clipboardData?.items || []);
    const imageFiles = items
      .filter(item => item.kind === 'file' && item.type.startsWith('image/'))
      .map(item => item.getAsFile())
      .filter((file): file is File => file !== null);

    if (imageFiles.length === 0) return;

    e.preventDefault();
    appendImages(imageFiles);

    const pastedText = e.clipboardData.getData('text');
    if (pastedText) {
      setInputValue(prev => `${prev}${pastedText}`);
    }
  };

  const handleRemoveImage = (id: string) => {
    setPendingImages(prev => {
      const target = prev.find(item => item.id === id);
      if (target) {
        URL.revokeObjectURL(target.previewUrl);
      }
      return prev.filter(item => item.id !== id);
    });
  };

  const canSubmit = Boolean(videoId) && !isAsking && (Boolean(inputValue.trim()) || pendingImages.length > 0);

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
                <QAMessage type="user" content={qa.userQuestion} imageUrls={qa.imageUrls} />
                {qa.aiAnswer?.trim() && <QAMessage type="ai" content={qa.aiAnswer} />}
              </React.Fragment>
            ))}
          </>
        )}

        {isAsking && (
          <div className="qa-panel__loading">
            <HiSparkles size={18} />
            <span>{isUploadingImages ? '上传图片中...' : 'AI 正在思考...'}</span>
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
        {pendingImages.length > 0 && (
          <div className="qa-panel__attachments">
            {pendingImages.map(image => (
              <div className="qa-panel__attachment" key={image.id}>
                <img src={image.previewUrl} alt={image.file.name} />
                <button type="button" onClick={() => handleRemoveImage(image.id)} aria-label="移除图片">
                  <HiXMark size={12} />
                </button>
              </div>
            ))}
          </div>
        )}

        <div className="qa-panel__composer">
          <input
            ref={imageInputRef}
            type="file"
            accept="image/*"
            multiple
            onChange={handleSelectImages}
            style={{ display: 'none' }}
            disabled={!videoId || isAsking}
          />
          <button
            type="button"
            className="qa-panel__attach-btn"
            onClick={() => imageInputRef.current?.click()}
            disabled={!videoId || isAsking || pendingImages.length >= 4}
            title="上传图片"
            aria-label="上传图片"
          >
            {pendingImages.length > 0 ? <HiPhoto size={16} /> : <HiPaperClip size={16} />}
          </button>

          <textarea
            ref={inputRef}
            rows={1}
            placeholder={pendingImages.length > 0 ? '可继续输入文字问题...' : '输入你的问题...'}
            value={inputValue}
            onChange={e => setInputValue(e.target.value)}
            onPaste={handlePaste}
            onKeyDown={handleKeyDown}
            onCompositionStart={() => {
              isComposingRef.current = true;
            }}
            onCompositionEnd={() => {
              isComposingRef.current = false;
            }}
            disabled={!videoId || isAsking}
          />
          <button className="qa-panel__send-btn" onClick={handleSubmit} disabled={!canSubmit} aria-label="发送问题" title="发送">
            <HiPaperAirplane size={16} />
            {isAsking ? '...' : '发送'}
          </button>
        </div>
        <div className="qa-panel__input-hint">Enter 发送 · Shift+Enter 换行 · Ctrl+V 粘贴图片</div>
      </div>
    </div>
  );
};

export default QAPanel;
