import './Skeleton.scss';
import React from 'react';
import Skeleton from './Skeleton';

interface LectureSkeletonProps {
  paragraphCount?: number;
}

const LectureSkeleton: React.FC<LectureSkeletonProps> = ({ paragraphCount = 3 }) => {
  return (
    <div className="lecture-skeleton">
      <div className="lecture-skeleton__header">
        <Skeleton type="title" width="40%" height={28} />
      </div>

      <div className="lecture-skeleton__meta">
        <Skeleton type="text" width={80} height={12} />
        <Skeleton type="text" width={100} height={12} />
      </div>

      {Array.from({ length: paragraphCount }).map((_, index) => (
        <div key={index} className="lecture-skeleton__paragraph">
          <Skeleton type="text" width="100%" height={14} />
          <Skeleton type="text" width="95%" height={14} />
          <Skeleton type="text" width="88%" height={14} />
          <Skeleton type="text" width="70%" height={14} />
        </div>
      ))}
    </div>
  );
};

export default LectureSkeleton;
