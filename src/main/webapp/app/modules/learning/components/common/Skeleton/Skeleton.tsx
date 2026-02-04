import './Skeleton.scss';
import React from 'react';

interface SkeletonProps {
  type?: 'text' | 'title' | 'avatar' | 'button' | 'card';
  width?: string | number;
  height?: string | number;
  className?: string;
}

const Skeleton: React.FC<SkeletonProps> = ({ type = 'text', width, height, className = '' }) => {
  const style: React.CSSProperties = {};

  if (width) {
    style.width = typeof width === 'number' ? `${width}px` : width;
  }
  if (height) {
    style.height = typeof height === 'number' ? `${height}px` : height;
  }

  return <div className={`skeleton skeleton--${type} ${className}`} style={style} aria-hidden="true" />;
};

export default Skeleton;
