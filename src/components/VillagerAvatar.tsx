import { useState } from 'react';

interface VillagerAvatarProps {
  id: string;
  name: string;
  size?: 'sm' | 'md' | 'lg';
  accentColor?: string;
}

export function VillagerAvatar({
  id,
  name,
  size = 'md',
  accentColor,
}: VillagerAvatarProps) {
  const [imgError, setImgError] = useState(false);
  const portraitSrc = `/portraits/portrait_${id.toLowerCase()}.webp`;

  if (imgError) {
    return (
      <span
        className={`villager-avatar villager-avatar--${size} villager-avatar--fallback`}
        style={accentColor ? { backgroundColor: accentColor } : undefined}
        aria-hidden="true"
      >
        {name.charAt(0).toUpperCase()}
      </span>
    );
  }

  return (
    <span className={`villager-avatar villager-avatar--${size}`}>
      <img
        src={portraitSrc}
        alt={`${name} portrait`}
        loading="lazy"
        decoding="async"
        onError={() => setImgError(true)}
      />
    </span>
  );
}
