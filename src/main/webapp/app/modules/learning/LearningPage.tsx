import './LearningPage.scss';

import React, { useState } from 'react';
import { HiChevronLeft, HiChevronRight } from 'react-icons/hi2';
import FileTree from './components/FileTree/FileTree';
import LecturePanel from './components/LecturePanel/LecturePanel';
import QAPanel from './components/QAPanel/QAPanel';
import { generateLecture } from './api/learningApi';

export const LearningPage = () => {
  const [selectedVideoId, setSelectedVideoId] = useState<number | null>(null);
  const [isQAPanelVisible, setIsQAPanelVisible] = useState(true);
  const [isFileTreeVisible, setIsFileTreeVisible] = useState(true);
  const [lectureRefreshKey, setLectureRefreshKey] = useState(0);
  const [isUpdatingLecture, setIsUpdatingLecture] = useState(false);

  const handleVideoSelect = (videoId: number) => {
    setSelectedVideoId(videoId);
  };

  const handleLectureUpdate = () => {
    // 讲稿更新后的回调
  };

  const handleUpdateLecture = async (prompt: string) => {
    if (!selectedVideoId || isUpdatingLecture) return;
    setIsUpdatingLecture(true);
    try {
      await generateLecture(selectedVideoId, prompt);
      setLectureRefreshKey(prev => prev + 1);
    } catch (err) {
      console.error('Failed to update lecture:', err);
    } finally {
      setIsUpdatingLecture(false);
    }
  };

  const toggleQAPanel = () => {
    setIsQAPanelVisible(!isQAPanelVisible);
  };

  const toggleFileTree = () => {
    setIsFileTreeVisible(!isFileTreeVisible);
  };

  return (
    <div className="learning-page">
      {isFileTreeVisible && (
        <div className="learning-page__file-tree">
          <FileTree onVideoSelect={handleVideoSelect} selectedVideoId={selectedVideoId} />
        </div>
      )}

      <button
        className={`learning-page__file-tree-toggle ${!isFileTreeVisible ? 'learning-page__file-tree-toggle--collapsed' : ''}`}
        onClick={toggleFileTree}
        title={isFileTreeVisible ? '收起文件树' : '展开文件树'}
      >
        {isFileTreeVisible ? <HiChevronLeft size={16} /> : <HiChevronRight size={16} />}
      </button>

      <div className="learning-page__lecture-panel">
        <LecturePanel key={lectureRefreshKey} videoId={selectedVideoId} onLectureUpdate={handleLectureUpdate} />
      </div>

      {isQAPanelVisible && (
        <div className="learning-page__qa-panel">
          <QAPanel videoId={selectedVideoId} onUpdateLecture={handleUpdateLecture} isUpdatingLecture={isUpdatingLecture} />
        </div>
      )}

      <button
        className={`learning-page__qa-toggle ${!isQAPanelVisible ? 'learning-page__qa-toggle--collapsed' : ''}`}
        onClick={toggleQAPanel}
        title={isQAPanelVisible ? '隐藏问答' : '显示问答'}
      >
        {isQAPanelVisible ? <HiChevronRight size={16} /> : <HiChevronLeft size={16} />}
      </button>
    </div>
  );
};

export default LearningPage;
