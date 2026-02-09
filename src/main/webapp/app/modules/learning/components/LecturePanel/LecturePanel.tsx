import './LecturePanel.scss';

import React, { useEffect, useState, useCallback } from 'react';
import ReactMarkdown from 'react-markdown';
import { HiBookOpen, HiVideoCamera, HiDocumentText, HiArrowPath, HiClock, HiExclamationCircle } from 'react-icons/hi2';
import {
  getVideo,
  getLecturesByVideoId,
  generateLecture,
  retryVideoProcess,
  regenerateLectureForVideo,
  getStatusDisplay,
  VideoDTO,
  LectureDTO,
} from '../../api/learningApi';
import { LectureSkeleton } from '../common/Skeleton';

const GENERATE_STEPS = ['正在分析视频字幕...', '正在理解内容结构...', '正在生成学习讲稿...', '正在优化排版格式...'];

// 需要轮询的状态
const POLLING_STATUSES = ['PROCESSING', 'SUBTITLED', 'GENERATING_LECTURE'];

interface LecturePanelProps {
  videoId: number | null;
  onLectureUpdate: () => void;
}

const LecturePanel: React.FC<LecturePanelProps> = ({ videoId, onLectureUpdate }) => {
  const [video, setVideo] = useState<VideoDTO | null>(null);
  const [lecture, setLecture] = useState<LectureDTO | null>(null);
  const [allLectures, setAllLectures] = useState<LectureDTO[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const [isGenerating, setIsGenerating] = useState(false);
  const [generateStep, setGenerateStep] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [isRetrying, setIsRetrying] = useState(false);
  const [isRegeneratingLecture, setIsRegeneratingLecture] = useState(false);

  const loadVideoAndLecture = useCallback(async (id: number, showLoading = true) => {
    if (showLoading) setIsLoading(true);
    setError(null);
    try {
      const [videoData, lectures] = await Promise.all([getVideo(id), getLecturesByVideoId(id)]);
      setVideo(videoData);
      setAllLectures(lectures);
      setLecture(lectures.find(l => l.isLatest) || null);
    } catch (err) {
      setError('加载失败，请重试');
      console.error('Failed to load video/lecture:', err);
    } finally {
      if (showLoading) setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    if (videoId) {
      loadVideoAndLecture(videoId);
    } else {
      setVideo(null);
      setLecture(null);
      setAllLectures([]);
    }
  }, [videoId, loadVideoAndLecture]);

  // 轮询处理中的视频状态
  useEffect(() => {
    if (!videoId || !video) return;

    const shouldPoll = POLLING_STATUSES.includes(video.status || '');
    if (!shouldPoll) return;

    const pollInterval = setInterval(() => {
      loadVideoAndLecture(videoId, false);
    }, 3000); // 每 3 秒轮询一次

    return () => clearInterval(pollInterval);
  }, [videoId, video?.status, loadVideoAndLecture]);

  useEffect(() => {
    if (!isGenerating) {
      setGenerateStep(0);
      return;
    }

    const interval = setInterval(() => {
      setGenerateStep(prev => (prev + 1) % GENERATE_STEPS.length);
    }, 2000);

    return () => clearInterval(interval);
  }, [isGenerating]);

  const handleGenerateLecture = async () => {
    if (!videoId) return;
    setIsGenerating(true);
    setError(null);
    try {
      await generateLecture(videoId);
      const lectures = await getLecturesByVideoId(videoId);
      setAllLectures(lectures);
      setLecture(lectures.find(l => l.isLatest) || null);
      onLectureUpdate();
    } catch (err) {
      setError('生成讲稿失败，请重试');
      console.error('Failed to generate lecture:', err);
    } finally {
      setIsGenerating(false);
    }
  };

  const handleRetryProcess = async () => {
    if (!videoId || isRetrying) return;
    setIsRetrying(true);
    setError(null);
    try {
      await retryVideoProcess(videoId);
      // 重试后开始轮询
      await loadVideoAndLecture(videoId, false);
    } catch (err) {
      setError('重试失败，请稍后再试');
      console.error('Failed to retry process:', err);
    } finally {
      setIsRetrying(false);
    }
  };

  const handleRegenerateLecture = async () => {
    if (!videoId || isRegeneratingLecture) return;
    setIsRegeneratingLecture(true);
    setError(null);
    try {
      await regenerateLectureForVideo(videoId);
      await loadVideoAndLecture(videoId, false);
      onLectureUpdate();
    } catch (err) {
      setError('重新生成讲稿失败，请稍后再试');
      console.error('Failed to regenerate lecture:', err);
    } finally {
      setIsRegeneratingLecture(false);
    }
  };

  const handleVersionChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    const selectedId = parseInt(e.target.value, 10);
    const selected = allLectures.find(l => l.id === selectedId);
    if (selected) {
      setLecture(selected);
    }
  };

  const formatLectureContent = (content: string): string => {
    if (!content) return '';

    return content
      .replace(/\*\*A:/g, '\n\n**A:')
      .replace(/([^\n])\*\*Q(\d+)/g, '$1\n\n**Q$2')
      .replace(/([^\n])问\s*:/g, '$1\n\n问:')
      .replace(/([^\n])答\s*:/g, '$1\n\n答:')
      .replace(/\n{3,}/g, '\n\n');
  };

  // 获取视频处理状态显示
  const statusDisplay = getStatusDisplay(video?.status);
  const isProcessing = POLLING_STATUSES.includes(video?.status || '');
  const isFailed = video?.status === 'SUBTITLE_FAILED' || video?.status === 'LECTURE_FAILED' || video?.status === 'NEED_REUPLOAD';
  const isCompleted = video?.status === 'COMPLETED';

  if (!videoId) {
    return (
      <div className="lecture-panel lecture-panel--empty">
        <div className="lecture-panel__placeholder">
          <span className="lecture-panel__placeholder-icon">
            <HiBookOpen size={64} />
          </span>
          <h3>选择一个视频开始学习</h3>
          <p>从左侧文件夹中选择要学习的视频内容</p>
        </div>
      </div>
    );
  }

  if (isLoading) {
    return (
      <div className="lecture-panel">
        <div className="lecture-panel__header lecture-panel__header--loading">
          <div className="lecture-panel__title">
            <span className="lecture-panel__title-icon">
              <HiVideoCamera size={20} />
            </span>
            <h2>加载中...</h2>
          </div>
        </div>
        <div className="lecture-panel__content">
          <LectureSkeleton paragraphCount={3} />
        </div>
      </div>
    );
  }

  if (error && !video) {
    return (
      <div className="lecture-panel lecture-panel--empty">
        <div className="lecture-panel__error">
          <HiExclamationCircle size={48} />
          <p>{error}</p>
          <button onClick={() => loadVideoAndLecture(videoId)}>
            <HiArrowPath size={14} /> 重试
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="lecture-panel">
      <div className="lecture-panel__header">
        <div className="lecture-panel__title">
          <span className="lecture-panel__title-icon">
            <HiVideoCamera size={24} />
          </span>
          <h2>{video?.title || '视频标题'}</h2>
          {video?.status && video.status !== 'COMPLETED' && (
            <span className={`lecture-panel__status lecture-panel__status--${statusDisplay.color}`}>{statusDisplay.text}</span>
          )}
        </div>
        <div className="lecture-panel__toolbar">
          {allLectures.length > 0 && (
            <select className="lecture-panel__version-select" value={lecture?.id || ''} onChange={handleVersionChange}>
              {allLectures
                .filter(l => l.version <= 100)
                .map(l => (
                  <option key={l.id} value={l.id}>
                    v{l.version} {l.isLatest ? '(最新)' : ''}
                  </option>
                ))}
            </select>
          )}
        </div>
      </div>

      <div className="lecture-panel__content">
        {/* 处理中状态 */}
        {isProcessing && !lecture && (
          <div
            className="lecture-panel__processing"
            style={{ minHeight: 'min(460px, calc(100vh - 260px))', display: 'grid', placeItems: 'center' }}
          >
            <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', textAlign: 'center' }}>
              <div className="lecture-panel__generating-spinner" />
              <h3>{statusDisplay.text}</h3>
              <p>视频正在自动处理中，请稍候...</p>
              <div className="lecture-panel__generating-progress">
                <span className={`lecture-panel__generating-dot ${video?.status === 'PROCESSING' ? 'active' : ''}`} />
                <span
                  className={`lecture-panel__generating-dot ${video?.status === 'SUBTITLED' || video?.status === 'GENERATING_LECTURE' ? 'active' : ''}`}
                />
                <span className={`lecture-panel__generating-dot ${video?.status === 'GENERATING_LECTURE' ? 'active' : ''}`} />
              </div>
            </div>
          </div>
        )}

        {/* 处理失败状态 */}
        {isFailed && !lecture && (
          <div className="lecture-panel__failed">
            <HiExclamationCircle size={64} className="lecture-panel__failed-icon" />
            <h3>{statusDisplay.text}</h3>
            <p>
              {video?.status === 'SUBTITLE_FAILED' && '字幕提取过程中出现问题，可尝试重试一次'}
              {video?.status === 'LECTURE_FAILED' && '讲解生成过程中出现问题，可尝试重试一次'}
              {video?.status === 'NEED_REUPLOAD' && '当前视频需要重新上传后才能继续生成字幕和讲稿'}
            </p>
            {video?.status === 'LECTURE_FAILED' && (
              <button className="lecture-panel__retry-btn" onClick={handleRegenerateLecture} disabled={isRegeneratingLecture}>
                {isRegeneratingLecture ? (
                  <>
                    <HiClock size={18} /> 提交中...
                  </>
                ) : (
                  <>
                    <HiArrowPath size={18} /> 重新生成讲稿
                  </>
                )}
              </button>
            )}
            {video?.status !== 'LECTURE_FAILED' && statusDisplay.canRetry && (
              <button className="lecture-panel__retry-btn" onClick={handleRetryProcess} disabled={isRetrying}>
                {isRetrying ? (
                  <>
                    <HiClock size={18} /> 重试中...
                  </>
                ) : (
                  <>
                    <HiArrowPath size={18} /> 重试处理
                  </>
                )}
              </button>
            )}
          </div>
        )}

        {/* 无讲稿且已完成处理 */}
        {!lecture && isCompleted && (
          <div className="lecture-panel__no-lecture">
            {isGenerating ? (
              <div className="lecture-panel__generating">
                <div className="lecture-panel__generating-spinner" />
                <h3>AI 正在为你生成讲稿</h3>
                <p className="lecture-panel__generating-step">{GENERATE_STEPS[generateStep]}</p>
                <div className="lecture-panel__generating-progress">
                  {GENERATE_STEPS.map((_, index) => (
                    <span key={index} className={`lecture-panel__generating-dot ${index <= generateStep ? 'active' : ''}`} />
                  ))}
                </div>
              </div>
            ) : (
              <>
                <span className="lecture-panel__no-lecture-icon">
                  <HiDocumentText size={72} />
                </span>
                <h3>该视频暂无讲稿</h3>
                <p>AI 将根据视频字幕为你生成清晰易懂的学习讲稿</p>
                <button className="lecture-panel__generate-btn" onClick={handleRegenerateLecture} disabled={isRegeneratingLecture}>
                  <HiArrowPath size={18} /> {isRegeneratingLecture ? '提交中...' : '重新生成讲稿'}
                </button>
              </>
            )}
          </div>
        )}

        {/* 有讲稿 */}
        {lecture && (
          <div className="lecture-panel__lecture">
            <div className="lecture-panel__lecture-meta">
              <span>版本 v{lecture.version}</span>
              <span>•</span>
              <span>
                {lecture.sourceType === 'SUBTITLE' ? '基于字幕生成' : lecture.sourceType === 'QA_UPDATE' ? '结合问答更新' : '手动编辑'}
              </span>
            </div>
            <div className="lecture-panel__lecture-content markdown-body">
              <ReactMarkdown>{formatLectureContent(lecture.content)}</ReactMarkdown>
            </div>
          </div>
        )}
      </div>

      {lecture && (
        <div className="lecture-panel__footer">
          <button className="lecture-panel__action-btn" onClick={handleGenerateLecture} disabled={isGenerating}>
            {isGenerating ? (
              <>
                <HiClock size={16} /> 生成中...
              </>
            ) : (
              <>
                <HiArrowPath size={16} /> 重新生成
              </>
            )}
          </button>
        </div>
      )}
    </div>
  );
};

export default LecturePanel;
