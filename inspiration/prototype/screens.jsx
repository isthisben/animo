// Animo screens — Onboarding, Home, Personal, PPG, Team, Interventions, Notifications
// Each screen receives { state, setState, tokens } and returns JSX.
// Tokens = design system values; changes based on palette/type/density/tone tweaks.

const { useState, useEffect, useRef } = React;

// ─── Primitives ───────────────────────────────────────────────
function Chip({ children, tone = 'neutral', tokens }) {
  const bg = {
    neutral: tokens.chipNeutralBg,
    warm: tokens.chipWarmBg,
    cool: tokens.chipCoolBg,
    danger: tokens.chipDangerBg,
  }[tone];
  const fg = {
    neutral: tokens.ink,
    warm: tokens.emberDeep,
    cool: tokens.coolDeep,
    danger: '#8a1e0a',
  }[tone];
  return (
    <span style={{
      display: 'inline-flex', alignItems: 'center', gap: 6,
      padding: '4px 10px', borderRadius: 999,
      background: bg, color: fg,
      fontSize: 11, letterSpacing: 0.5, fontFamily: tokens.fontMono,
      textTransform: 'uppercase', fontWeight: 500,
    }}>{children}</span>
  );
}

function Card({ children, style, tokens, onClick }) {
  return (
    <div onClick={onClick} style={{
      background: tokens.card, borderRadius: 20,
      padding: tokens.density === 'minimal' ? 20 : 16,
      border: `1px solid ${tokens.cardBorder}`,
      cursor: onClick ? 'pointer' : 'default',
      ...style,
    }}>{children}</div>
  );
}

function SectionLabel({ children, tokens }) {
  return (
    <div style={{
      fontFamily: tokens.fontMono, fontSize: 11, letterSpacing: 1.5,
      textTransform: 'uppercase', color: tokens.inkSoft, marginBottom: 10,
    }}>{children}</div>
  );
}

function Sparkline({ data, color, width = 260, height = 40 }) {
  if (!data || !data.length) return null;
  const max = Math.max(...data), min = Math.min(...data);
  const range = max - min || 1;
  const pts = data.map((v, i) => {
    const x = (i / (data.length - 1)) * width;
    const y = height - ((v - min) / range) * height;
    return `${x},${y}`;
  }).join(' ');
  const area = `0,${height} ${pts} ${width},${height}`;
  return (
    <svg width={width} height={height} viewBox={`0 0 ${width} ${height}`} style={{ display: 'block' }}>
      <defs>
        <linearGradient id={`spg-${color.replace('#','')}`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={color} stopOpacity="0.35"/>
          <stop offset="100%" stopColor={color} stopOpacity="0"/>
        </linearGradient>
      </defs>
      <polygon points={area} fill={`url(#spg-${color.replace('#','')})`} />
      <polyline points={pts} stroke={color} strokeWidth="1.75" fill="none" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

// ─── 1. Onboarding / PPG Pairing ────────────────────────────────
function OnboardingScreen({ state, setState, tokens, go }) {
  const [step, setStep] = useState(state.onbStep || 0);
  useEffect(() => { setState(s => ({ ...s, onbStep: step })); }, [step]);

  const next = () => step < 3 ? setStep(step + 1) : go('home');

  return (
    <div style={{
      minHeight: '100%', background: tokens.bgWarm, padding: 24,
      display: 'flex', flexDirection: 'column',
      color: tokens.ink, fontFamily: tokens.fontSans,
    }}>
      {/* Progress dots */}
      <div style={{ display: 'flex', gap: 6, marginBottom: 32 }}>
        {[0,1,2,3].map(i => (
          <div key={i} style={{
            flex: 1, height: 3, borderRadius: 2,
            background: i <= step ? tokens.emberMid : tokens.hairline,
            transition: 'background 0.3s',
          }}/>
        ))}
      </div>

      {step === 0 && (
        <div style={{ flex: 1, display: 'flex', flexDirection: 'column', justifyContent: 'space-between' }}>
          <div>
            <div style={{ marginBottom: 40, display: 'flex', justifyContent: 'center' }}>
              <Flame score={78} size={220} palette={tokens.flamePalette} variant={tokens.flameVariant} label={false} />
            </div>
            <h1 style={{
              fontFamily: tokens.fontDisplay, fontStyle: 'italic',
              fontSize: 48, lineHeight: 1, margin: 0, color: tokens.emberDeep,
              fontWeight: 500, letterSpacing: -1,
            }}>
              Don't let it<br/>burn out.
            </h1>
            <p style={{ fontSize: 16, lineHeight: 1.5, color: tokens.inkSoft, marginTop: 20, maxWidth: 320 }}>
              Animo watches over your shift — heartbeat, breath, and rest — so the team's fire keeps steady.
            </p>
          </div>
          <button onClick={next} style={btnStyle(tokens, 'primary')}>Begin</button>
        </div>
      )}

      {step === 1 && (
        <div style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
          <SectionLabel tokens={tokens}>Step 2 of 4</SectionLabel>
          <h2 style={h2Style(tokens)}>Pair your PPG sensor</h2>
          <p style={{ color: tokens.inkSoft, lineHeight: 1.5, marginBottom: 28 }}>
            Wear the band on your non-dominant wrist. We'll read pulse waveform and HRV — not ECG, not location.
          </p>
          <Card tokens={tokens} style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 12 }}>
            <div style={{
              width: 48, height: 48, borderRadius: 12,
              background: tokens.emberGlow,
              display: 'flex', alignItems: 'center', justifyContent: 'center',
              fontSize: 20,
            }}>
              <div style={{
                width: 10, height: 10, borderRadius: '50%', background: tokens.emberMid,
                animation: 'pulseDot 1.1s ease-in-out infinite',
              }}/>
            </div>
            <div style={{ flex: 1 }}>
              <div style={{ fontWeight: 500 }}>Animo Band · A2</div>
              <div style={{ fontSize: 13, color: tokens.inkSoft }}>Found nearby · 92% battery</div>
            </div>
            <Chip tokens={tokens} tone="warm">Ready</Chip>
          </Card>
          <Card tokens={tokens} style={{ display: 'flex', alignItems: 'center', gap: 14, opacity: 0.55 }}>
            <div style={{ width: 48, height: 48, borderRadius: 12, background: tokens.hairline }}/>
            <div style={{ flex: 1 }}>
              <div style={{ fontWeight: 500 }}>Apple Watch</div>
              <div style={{ fontSize: 13, color: tokens.inkSoft }}>Not connected</div>
            </div>
          </Card>
          <div style={{ flex: 1 }}/>
          <button onClick={next} style={btnStyle(tokens, 'primary')}>Connect Animo Band</button>
        </div>
      )}

      {step === 2 && (
        <div style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
          <SectionLabel tokens={tokens}>Step 3 of 4</SectionLabel>
          <h2 style={h2Style(tokens)}>Join your shift</h2>
          <p style={{ color: tokens.inkSoft, lineHeight: 1.5, marginBottom: 24 }}>
            Your shift team shares one collective fire. Individual data stays private; only aggregate glow is visible.
          </p>
          {[
            { t: 'ER · Night · Ward 4B', m: '12 nurses · shift ends 07:00', sel: true },
            { t: 'ER · Day · Ward 4B', m: '14 nurses · next shift', sel: false },
            { t: 'Trauma Unit · On-call', m: '5 nurses', sel: false },
          ].map((o,i) => (
            <Card key={i} tokens={tokens} style={{
              marginBottom: 10,
              border: o.sel ? `2px solid ${tokens.emberMid}` : `1px solid ${tokens.cardBorder}`,
              background: o.sel ? tokens.emberGlow : tokens.card,
            }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <MiniFlame score={o.sel ? 78 : 55} size={28} palette={tokens.flamePalette}/>
                <div style={{ flex: 1 }}>
                  <div style={{ fontWeight: 500 }}>{o.t}</div>
                  <div style={{ fontSize: 13, color: tokens.inkSoft }}>{o.m}</div>
                </div>
                <div style={{
                  width: 20, height: 20, borderRadius: '50%',
                  border: `2px solid ${o.sel ? tokens.emberMid : tokens.hairline}`,
                  background: o.sel ? tokens.emberMid : 'transparent',
                }}/>
              </div>
            </Card>
          ))}
          <div style={{ flex: 1 }}/>
          <button onClick={next} style={btnStyle(tokens, 'primary')}>Continue</button>
        </div>
      )}

      {step === 3 && (
        <div style={{ flex: 1, display: 'flex', flexDirection: 'column' }}>
          <SectionLabel tokens={tokens}>Step 4 of 4</SectionLabel>
          <h2 style={h2Style(tokens)}>Privacy, your way</h2>
          <p style={{ color: tokens.inkSoft, lineHeight: 1.5, marginBottom: 24 }}>
            You choose what the team sees. Nothing goes to management.
          </p>
          {[
            { t: 'Contribute anonymously to shift fire', d: 'Your metrics influence the glow, not your name.', on: true },
            { t: 'Allow peer check-ins', d: 'Teammates can send a ember tap if you look low.', on: true },
            { t: 'Share fatigue flags with shift lead', d: 'Off by default — you control this.', on: false },
          ].map((o,i) => (
            <Card key={i} tokens={tokens} style={{ marginBottom: 10 }}>
              <div style={{ display: 'flex', alignItems: 'flex-start', gap: 12 }}>
                <div style={{ flex: 1 }}>
                  <div style={{ fontWeight: 500 }}>{o.t}</div>
                  <div style={{ fontSize: 13, color: tokens.inkSoft, marginTop: 2 }}>{o.d}</div>
                </div>
                <Toggle on={o.on} tokens={tokens}/>
              </div>
            </Card>
          ))}
          <div style={{ flex: 1 }}/>
          <button onClick={next} style={btnStyle(tokens, 'primary')}>Light the fire</button>
        </div>
      )}
    </div>
  );
}

function Toggle({ on, tokens }) {
  return (
    <div style={{
      width: 40, height: 22, borderRadius: 999, padding: 2,
      background: on ? tokens.emberMid : tokens.hairline,
      display: 'flex', alignItems: 'center',
      justifyContent: on ? 'flex-end' : 'flex-start',
      transition: 'background 0.2s',
    }}>
      <div style={{ width: 18, height: 18, borderRadius: '50%', background: '#fff' }}/>
    </div>
  );
}

function btnStyle(tokens, variant = 'primary') {
  const v = {
    primary: { bg: tokens.emberDeep, fg: '#fffaf0', border: 'none' },
    secondary: { bg: 'transparent', fg: tokens.ink, border: `1px solid ${tokens.hairline}` },
    ghost: { bg: tokens.emberGlow, fg: tokens.emberDeep, border: 'none' },
  }[variant];
  return {
    padding: '16px 20px', borderRadius: 14,
    background: v.bg, color: v.fg, border: v.border,
    fontSize: 16, fontWeight: 500, cursor: 'pointer',
    fontFamily: tokens.fontSans,
    letterSpacing: 0.1,
  };
}

function h2Style(tokens) {
  return {
    fontFamily: tokens.fontDisplay, fontStyle: 'italic',
    fontSize: 36, lineHeight: 1.05, margin: '6px 0 10px',
    color: tokens.emberDeep, fontWeight: 500, letterSpacing: -0.5,
  };
}

Object.assign(window, { OnboardingScreen, Chip, Card, SectionLabel, Sparkline, Toggle, btnStyle, h2Style });
