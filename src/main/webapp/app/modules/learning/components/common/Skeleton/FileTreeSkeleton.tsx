import './Skeleton.scss';
import React from 'react';
import Skeleton from './Skeleton';

interface FileTreeSkeletonProps {
  count?: number;
}

const FileTreeSkeleton: React.FC<FileTreeSkeletonProps> = ({ count = 5 }) => {
  const items = [
    { indent: 0, width: '70%' },
    { indent: 1, width: '60%' },
    { indent: 1, width: '80%' },
    { indent: 0, width: '65%' },
    { indent: 1, width: '55%' },
  ];

  return (
    <div className="file-tree-skeleton">
      {items.slice(0, count).map((item, index) => (
        <div
          key={index}
          className="file-tree-skeleton__item"
          style={{
            paddingLeft: `${item.indent * 16 + 12}px`,
            animationDelay: `${index * 100}ms`,
          }}
        >
          <Skeleton type="avatar" width={18} height={18} />
          <Skeleton type="text" width={item.width} height={14} />
        </div>
      ))}
    </div>
  );
};

export default FileTreeSkeleton;
