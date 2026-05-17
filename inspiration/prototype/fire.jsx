// Flame — animated SVG fire that scales with a 0-100 "ember" score.
// Uses layered radial-gradient blobs with CSS flicker animation.
// Variants: 'realistic' (default), 'abstract' (ember glow), 'particle', 'candle', 'bonfire'.

function Flame({ score = 60, variant = 'realistic', size = 180, palette = 'ember', label = true, style = {} }) {
  // normalize 0..1
  const s = Math.max(0.05, Math.min(1, score / 100));
  const uid = React.useMemo(() => 'fl-' + Math.random().toString(36).slice(2, 8), []);

  // palette mapping
  const palettes = {
    ember: {
      core: '#fff5c8', hot: '#ffd36b', mid: '#ff9a3c', base: '#e0521c', deep: '#8a1e0a',
      glow: 'rgba(255,150,60,0.45)', ash: '#6b4a3a',
    },
    cool: {
      core: '#ffffff', hot: '#cfe7ff', mid: '#7fb0ff', base: '#3a6fd8', deep: '#1a2e66',
      glow: 'rgba(120,170,255,0.35)', ash: '#4a5a7a',
    },
  };
  const p = palettes[palette] || palettes.ember;

  if (variant === 'abstract') {
    return (
      <div style={{ position: 'relative', width: size, height: size, display: 'flex', alignItems: 'center', justifyContent: 'center', ...style }}>
        <div style={{
          position: 'absolute', width: size * (0.55 + s * 0.35), height: size * (0.55 + s * 0.35),
          borderRadius: '50%',
          background: `radial-gradient(circle, ${p.core} 0%, ${p.hot} ${15 + s * 15}%, ${p.mid} ${40 + s * 10}%, ${p.base} ${70}%, transparent 100%)`,
          filter: `blur(${2 + s * 2}px)`,
          animation: 'emberPulse 2.6s ease-in-out infinite',
          opacity: 0.35 + s * 0.6,
        }} />
        <div style={{
          position: 'absolute', width: size * 0.35, height: size * 0.35, borderRadius: '50%',
          background: `radial-gradient(circle, ${p.core}, ${p.hot} 60%, transparent)`,
          filter: 'blur(6px)',
          animation: 'emberPulse 1.8s ease-in-out infinite reverse',
        }} />
        {label && <FlameLabel score={score} palette={p} />}
      </div>
    );
  }

  if (variant === 'particle') {
    const particles = Array.from({ length: Math.round(6 + s * 14) });
    return (
      <div style={{ position: 'relative', width: size, height: size, overflow: 'hidden', ...style }}>
        {particles.map((_, i) => {
          const delay = (i * 0.23) % 3;
          const x = 20 + (i * 37) % 60;
          const sz = 4 + ((i * 13) % 10);
          return (
            <div key={i} style={{
              position: 'absolute', left: `${x}%`, bottom: 0,
              width: sz, height: sz, borderRadius: '50%',
              background: `radial-gradient(circle, ${p.core}, ${p.mid} 60%, transparent)`,
              filter: 'blur(1px)',
              animation: `particleRise ${2.5 + (i % 5) * 0.3}s ease-out ${delay}s infinite`,
              opacity: 0.8,
            }} />
          );
        })}
        <div style={{
          position: 'absolute', bottom: 0, left: '50%', transform: 'translateX(-50%)',
          width: size * 0.7, height: 10, borderRadius: '50%',
          background: `radial-gradient(ellipse, ${p.base} 0%, ${p.deep} 60%, transparent)`,
          filter: 'blur(3px)',
        }} />
        {label && <FlameLabel score={score} palette={p} />}
      </div>
    );
  }

  // Realistic flame (default) — layered blurred blobs in an SVG-shaped frame
  const h = size * (0.4 + s * 0.55); // flame height
  const w = size * (0.5 + s * 0.25);
  return (
    <div style={{ position: 'relative', width: size, height: size, display: 'flex', alignItems: 'flex-end', justifyContent: 'center', ...style }}>
      {/* Ambient glow */}
      <div style={{
        position: 'absolute', bottom: size * 0.1, left: '50%', transform: 'translateX(-50%)',
        width: size * 0.9, height: size * 0.6, borderRadius: '50%',
        background: `radial-gradient(ellipse at center, ${p.glow} 0%, transparent 70%)`,
        filter: 'blur(12px)', opacity: 0.6 + s * 0.4,
      }} />
      {/* Outer flame */}
      <div style={{
        position: 'absolute', bottom: size * 0.1,
        width: w, height: h,
        background: `radial-gradient(ellipse at 50% 100%, ${p.base} 0%, ${p.mid} 35%, ${p.hot} 65%, transparent 90%)`,
        borderRadius: '50% 50% 45% 45% / 70% 70% 30% 30%',
        filter: `blur(${3 + s * 2}px)`,
        animation: `flameFlicker ${1.8 - s * 0.4}s ease-in-out infinite`,
        transformOrigin: 'bottom center',
      }} />
      {/* Inner flame */}
      <div style={{
        position: 'absolute', bottom: size * 0.12,
        width: w * 0.6, height: h * 0.75,
        background: `radial-gradient(ellipse at 50% 100%, ${p.mid} 0%, ${p.hot} 50%, ${p.core} 80%, transparent 95%)`,
        borderRadius: '50% 50% 45% 45% / 75% 75% 25% 25%',
        filter: `blur(${1.5 + s}px)`,
        animation: `flameFlicker ${1.4 - s * 0.3}s ease-in-out infinite reverse`,
        transformOrigin: 'bottom center',
      }} />
      {/* Core hot spot */}
      <div style={{
        position: 'absolute', bottom: size * 0.14,
        width: w * 0.25, height: h * 0.4,
        background: `radial-gradient(ellipse at 50% 100%, ${p.core} 0%, ${p.hot} 70%, transparent 100%)`,
        borderRadius: '50% 50% 45% 45% / 70% 70% 30% 30%',
        filter: 'blur(1px)',
        animation: 'flameFlicker 1.1s ease-in-out infinite',
        transformOrigin: 'bottom center',
        opacity: s,
      }} />
      {/* Log base */}
      <div style={{
        position: 'absolute', bottom: size * 0.05, left: '50%', transform: 'translateX(-50%)',
        width: size * 0.75, height: size * 0.08, borderRadius: 4,
        background: `linear-gradient(180deg, ${p.ash} 0%, #2a1810 100%)`,
        boxShadow: `0 -4px 12px ${p.glow}`,
      }} />
      {/* Ember bed */}
      <div style={{
        position: 'absolute', bottom: size * 0.08, left: '50%', transform: 'translateX(-50%)',
        width: size * 0.65, height: 6, borderRadius: '50%',
        background: `radial-gradient(ellipse, ${p.hot} 0%, ${p.base} 40%, ${p.deep} 80%, transparent)`,
        filter: 'blur(2px)',
        animation: 'emberPulse 2s ease-in-out infinite',
      }} />
      {label && <FlameLabel score={score} palette={p} />}
    </div>
  );
}

function FlameLabel({ score, palette }) {
  const status = score >= 75 ? 'Strong' : score >= 50 ? 'Steady' : score >= 30 ? 'Low' : score >= 15 ? 'Smoldering' : 'At risk';
  return (
    <div style={{
      position: 'absolute', top: 8, right: 8,
      fontFamily: 'ui-monospace, SFMono-Regular, monospace',
      fontSize: 10, letterSpacing: 1.5, textTransform: 'uppercase',
      color: palette.deep, opacity: 0.7,
    }}>
      {status}
    </div>
  );
}

// Tiny flame for list items, avatars etc.
function MiniFlame({ score = 50, size = 24, palette = 'ember' }) {
  const s = Math.max(0.1, Math.min(1, score / 100));
  const p = palette === 'cool'
    ? { hot: '#cfe7ff', mid: '#7fb0ff', base: '#3a6fd8' }
    : { hot: '#ffd36b', mid: '#ff9a3c', base: '#e0521c' };
  return (
    <div style={{
      width: size, height: size, position: 'relative',
      display: 'flex', alignItems: 'flex-end', justifyContent: 'center',
    }}>
      <div style={{
        width: size * 0.55, height: size * (0.4 + s * 0.5),
        background: `radial-gradient(ellipse at 50% 100%, ${p.base}, ${p.mid} 50%, ${p.hot} 80%, transparent)`,
        borderRadius: '50% 50% 45% 45% / 70% 70% 30% 30%',
        filter: 'blur(1px)',
        animation: 'flameFlicker 1.6s ease-in-out infinite',
      }} />
    </div>
  );
}

Object.assign(window, { Flame, MiniFlame, FlameLabel });
