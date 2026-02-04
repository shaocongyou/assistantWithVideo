import './LecturePanel.scss';

import React, { useEffect, useState } from 'react';
import ReactMarkdown from 'react-markdown';
import { HiBookOpen, HiVideoCamera, HiDocumentText, HiSparkles, HiArrowPath, HiClock, HiExclamationCircle } from 'react-icons/hi2';
import { getVideo, getLecturesByVideoId, generateLecture, VideoDTO, LectureDTO } from '../../api/learningApi';
import { LectureSkeleton } from '../common/Skeleton';

const GENERATE_STEPS = ['正在分析视频字幕...', '正在理解内容结构...', '正在生成学习讲稿...', '正在优化排版格式...'];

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

  useEffect(() => {
    if (videoId) {
      loadVideoAndLecture(videoId);
    } else {
      setVideo(null);
      setLecture(null);
      setAllLectures([]);
    }
  }, [videoId]);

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

  const loadVideoAndLecture = async (id: number) => {
    setIsLoading(true);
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
      setIsLoading(false);
    }
  };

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
        {!lecture ? (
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
                <button className="lecture-panel__generate-btn" onClick={handleGenerateLecture}>
                  <HiSparkles size={18} /> 让 AI 生成讲稿
                </button>
              </>
            )}
          </div>
        ) : (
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
