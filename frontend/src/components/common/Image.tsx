import type { ImgHTMLAttributes, ReactElement } from 'react';

interface ImageProps extends Omit<ImgHTMLAttributes<HTMLImageElement>, 'width' | 'height' | 'alt'> {
  src: string;
  alt: string;
  // Required so the page doesn't shift while the image loads
  width: number;
  height: number;
  // Only for the above-the-fold image (logo, hero); everything else loads lazily
  priority?: boolean;
}

export function Image({ alt, priority = false, ...props }: ImageProps): ReactElement {
  return (
    <img
      {...props}
      alt={alt}
      loading={priority ? 'eager' : 'lazy'}
      decoding={priority ? 'sync' : 'async'}
      fetchPriority={priority ? 'high' : 'auto'}
    />
  );
}
