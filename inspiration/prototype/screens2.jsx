// Home, Personal, PPG, Team, Interventions, Notifications screens
const { useState: useState2, useEffect: useEffect2, useRef: useRef2 } = React;

// ─── 2. Home / Hearth ─────────────────────────────────────────
function HomeScreen({ state, setState, tokens, go }) {
  const myScore = state.myScore || 62;
  const teamScore = state.teamScore || 71;
  const timeLeft = '2h 14m';
  return (
    <div style={{ background: tokens.bgWarm, minHeight: '100%', fontFamily: tokens.fontSans, color: tokens.ink }}>
      {/* Hero — collective fire */}
      <div style={{
        padding: '20px 20px 12px',
        background: `linear-gradient(180deg, ${tokens.bgWarmDeep} 0%, ${tokens.bgWarm} 100%)`,
      }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 4 }}>
          <div>
            <div style={{ fontSize: 13, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1 }}>ER · NIGHT · 4B</div>
            <div style={{ fontFamily: tokens.fontDisplay, fontStyle: 'italic', fontSize: 28, color: tokens.emberDeep, fontWeight: 500, lineHeight: 1.1 }}>
              Good night, Emma.
            </div>
          </div>
          <div style={{ textAlign: 'right' }}>
            <div style={{ fontSize: 11, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1 }}>SHIFT</div>
            <div style={{ fontSize: 15, fontWeight: 500 }}>{timeLeft}</div>
          </div>
        </div>

        <div style={{ position: 'relative', marginTop: 10, display: 'flex', justifyContent: 'center' }}>
          <Flame score={teamScore} size={260} palette={tokens.flamePalette} variant={tokens.flameVariant} label={false}/>
          <div style={{
            position: 'absolute', top: 14, left: '50%', transform: 'translateX(-50%)',
            fontFamily: tokens.fontMono, fontSize: 10, letterSpacing: 1.5,
            color: tokens.inkSoft, textTransform: 'uppercase',
          }}>Shift Fire</div>
          <div style={{
            position: 'absolute', bottom: 10, left: '50%', transform: 'translateX(-50%)',
            textAlign: 'center',
          }}>
            <div style={{ fontFamily: tokens.fontDisplay, fontStyle: 'italic', fontSize: 56, color: tokens.emberDeep, lineHeight: 1, fontWeight: 500 }}>
              {teamScore}
            </div>
            <div style={{ fontSize: 12, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase', marginTop: 2 }}>
              steady · 12 of 12 tending
            </div>
          </div>
        </div>
      </div>

      {/* Me row */}
      <div style={{ padding: '8px 16px 0' }}>
        <Card tokens={tokens} onClick={() => go('personal')} style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 10 }}>
          <MiniFlame score={myScore} size={44} palette={tokens.flamePalette}/>
          <div style={{ flex: 1 }}>
            <div style={{ fontSize: 13, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase' }}>Your ember</div>
            <div style={{ fontSize: 22, fontWeight: 500, fontFamily: tokens.fontDisplay, fontStyle: 'italic', color: tokens.emberDeep }}>
              {myScore} · {myScore >= 60 ? 'holding' : 'dimming'}
            </div>
          </div>
          <div style={{ fontSize: 22, color: tokens.inkSoft }}>›</div>
        </Card>

        {/* Nudge / intervention */}
        {myScore < 70 && (
          <Card tokens={tokens} style={{
            background: tokens.emberGlow, border: `1px solid ${tokens.emberMid}33`,
            marginBottom: 10,
          }}>
            <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}>
              <div style={{ fontSize: 22, lineHeight: 1 }}>◐</div>
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 500, marginBottom: 2 }}>Your HRV just dipped</div>
                <div style={{ fontSize: 13, color: tokens.inkSoft, lineHeight: 1.4 }}>
                  2 minutes of box breathing can bring it back. Your fire needs you.
                </div>
                <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
                  <button onClick={() => go('intervention')} style={{ ...btnStyle(tokens, 'ghost'), padding: '8px 14px', fontSize: 13, background: tokens.emberDeep, color: '#fffaf0' }}>Breathe · 2 min</button>
                  <button style={{ ...btnStyle(tokens, 'secondary'), padding: '8px 14px', fontSize: 13 }}>Later</button>
                </div>
              </div>
            </div>
          </Card>
        )}

        {/* Quick tiles */}
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, marginBottom: 10 }}>
          <Card tokens={tokens} onClick={() => go('ppg')}>
            <div style={{ fontSize: 11, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase' }}>Pulse · live</div>
            <div style={{ display: 'flex', alignItems: 'baseline', gap: 4, marginTop: 4 }}>
              <div style={{ fontSize: 30, fontFamily: tokens.fontDisplay, fontStyle: 'italic', color: tokens.emberDeep, fontWeight: 500 }}>86</div>
              <div style={{ fontSize: 12, color: tokens.inkSoft }}>bpm</div>
            </div>
            <Sparkline data={[78,82,79,84,86,83,86,89,85,86]} color={tokens.emberMid} width={130} height={28}/>
          </Card>
          <Card tokens={tokens} onClick={() => go('team')}>
            <div style={{ fontSize: 11, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase' }}>Team</div>
            <div style={{ display: 'flex', alignItems: 'baseline', gap: 4, marginTop: 4 }}>
              <div style={{ fontSize: 30, fontFamily: tokens.fontDisplay, fontStyle: 'italic', color: tokens.emberDeep, fontWeight: 500 }}>12</div>
              <div style={{ fontSize: 12, color: tokens.inkSoft }}>on shift</div>
            </div>
            <div style={{ display: 'flex', gap: 3, marginTop: 10 }}>
              {[82,71,58,68,77,45,63,81,70,59,74,66].map((v,i) => (
                <div key={i} style={{
                  flex: 1, height: 22, borderRadius: 2,
                  background: `linear-gradient(180deg, transparent ${100-v}%, ${v<50 ? tokens.chipDangerBg : tokens.emberMid} ${100-v}%)`,
                  border: `1px solid ${tokens.hairline}`,
                }}/>
              ))}
            </div>
          </Card>
        </div>

        <Card tokens={tokens} onClick={() => go('intervention')} style={{ marginBottom: 10 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
              <div style={{ fontSize: 11, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase' }}>Kindling</div>
              <div style={{ fontWeight: 500, marginTop: 2 }}>Take a 2-minute break</div>
              <div style={{ fontSize: 13, color: tokens.inkSoft }}>Last break: 1h 47m ago</div>
            </div>
            <button style={{ ...btnStyle(tokens, 'ghost'), padding: '10px 16px', fontSize: 13 }}>Start</button>
          </div>
        </Card>

        {/* Peer glimmers */}
        <SectionLabel tokens={tokens}>On shift with you</SectionLabel>
        <Card tokens={tokens} style={{ padding: 0, overflow: 'hidden', marginBottom: 20 }}>
          {[
            { n: 'Maya K.', r: 'Triage', s: 81, t: 'bright' },
            { n: 'Jonah P.', r: 'Trauma 2', s: 45, t: 'low', flag: true },
            { n: 'Ana R.', r: 'Peds', s: 72, t: 'steady' },
            { n: 'Dev S.', r: 'Charge RN', s: 58, t: 'tiring' },
          ].map((p, i, arr) => (
            <div key={i} onClick={() => go('team')} style={{
              display: 'flex', alignItems: 'center', gap: 12,
              padding: '12px 16px',
              borderBottom: i < arr.length - 1 ? `1px solid ${tokens.hairline}` : 'none',
              cursor: 'pointer',
            }}>
              <MiniFlame score={p.s} size={28} palette={tokens.flamePalette}/>
              <div style={{ flex: 1 }}>
                <div style={{ fontSize: 15, fontWeight: 500 }}>{p.n}</div>
                <div style={{ fontSize: 12, color: tokens.inkSoft }}>{p.r} · {p.t}</div>
              </div>
              {p.flag && <Chip tokens={tokens} tone="danger">Check in?</Chip>}
            </div>
          ))}
        </Card>
      </div>
    </div>
  );
}

// ─── 3. Personal score + trends ───────────────────────────────
function PersonalScreen({ state, tokens, go }) {
  const myScore = state.myScore || 62;
  const factors = [
    { k: 'HRV', v: 42, delta: -8, unit: 'ms', tone: 'danger', note: 'lower than your baseline' },
    { k: 'Resting HR', v: 78, delta: +6, unit: 'bpm', tone: 'warm', note: 'elevated 2h' },
    { k: 'Respiratory', v: 18, delta: +2, unit: '/min', tone: 'neutral' },
    { k: 'Sleep', v: 5.2, delta: -1.8, unit: 'h', tone: 'warm', note: 'below 7h target' },
    { k: 'Shift length', v: 9.5, delta: 0, unit: 'h', tone: 'neutral' },
    { k: 'Self-reported', v: '6/10', delta: null, unit: '', tone: 'neutral', note: 'logged 3h ago' },
  ];

  const week = [68, 72, 65, 58, 74, 61, 62];
  const days = ['M','T','W','T','F','S','S'];

  return (
    <div style={{ background: tokens.bgWarm, minHeight: '100%', fontFamily: tokens.fontSans, color: tokens.ink }}>
      <div style={{ padding: '16px 20px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4, color: tokens.inkSoft }}>
          <span onClick={() => go('home')} style={{ cursor: 'pointer', fontSize: 18 }}>←</span>
          <span style={{ fontFamily: tokens.fontMono, fontSize: 11, letterSpacing: 1.5, textTransform: 'uppercase' }}>Your ember</span>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 20, marginTop: 10 }}>
          <Flame score={myScore} size={130} palette={tokens.flamePalette} variant={tokens.flameVariant} label={false}/>
          <div>
            <div style={{ fontSize: 64, fontFamily: tokens.fontDisplay, fontStyle: 'italic', color: tokens.emberDeep, lineHeight: 1, fontWeight: 500 }}>
              {myScore}
            </div>
            <div style={{ fontSize: 14, color: tokens.inkSoft, marginTop: 6, maxWidth: 140 }}>
              Holding steady, but HRV says you're carrying tension.
            </div>
          </div>
        </div>

        {/* Week trend */}
        <Card tokens={tokens} style={{ marginTop: 20 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 12 }}>
            <div>
              <SectionLabel tokens={tokens}>Last 7 days</SectionLabel>
              <div style={{ fontWeight: 500 }}>Avg 66 · ↓ 4 from prior week</div>
            </div>
            <Chip tokens={tokens} tone="warm">Trending down</Chip>
          </div>
          <div style={{ display: 'flex', alignItems: 'flex-end', gap: 8, height: 80, marginTop: 8 }}>
            {week.map((v, i) => (
              <div key={i} style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6 }}>
                <div style={{ flex: 1, width: '100%', display: 'flex', alignItems: 'flex-end', justifyContent: 'center' }}>
                  <div style={{
                    width: '70%',
                    height: `${v}%`,
                    borderRadius: 4,
                    background: i === week.length - 1
                      ? tokens.emberDeep
                      : `linear-gradient(180deg, ${tokens.emberMid} 0%, ${tokens.emberBase} 100%)`,
                    opacity: i === week.length - 1 ? 1 : 0.5,
                  }}/>
                </div>
                <div style={{ fontSize: 11, color: tokens.inkSoft, fontFamily: tokens.fontMono }}>{days[i]}</div>
              </div>
            ))}
          </div>
        </Card>

        {/* Factors */}
        <SectionLabel tokens={tokens} style={{ marginTop: 24 }}>What's shaping your fire</SectionLabel>
        <div style={{ marginTop: 10 }}>
          {factors.map((f, i) => (
            <Card key={i} tokens={tokens} style={{ marginBottom: 8, padding: 14 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <div style={{ flex: 1 }}>
                  <div style={{ fontSize: 12, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase' }}>{f.k}</div>
                  <div style={{ display: 'flex', alignItems: 'baseline', gap: 8, marginTop: 2 }}>
                    <div style={{ fontSize: 22, fontWeight: 500, fontFamily: tokens.fontDisplay, fontStyle: 'italic', color: tokens.emberDeep }}>{f.v}</div>
                    <div style={{ fontSize: 12, color: tokens.inkSoft }}>{f.unit}</div>
                    {f.delta !== null && f.delta !== 0 && (
                      <div style={{ fontSize: 12, color: f.delta < 0 ? '#8a1e0a' : tokens.inkSoft, fontFamily: tokens.fontMono }}>
                        {f.delta > 0 ? '+' : ''}{f.delta}
                      </div>
                    )}
                  </div>
                  {f.note && <div style={{ fontSize: 12, color: tokens.inkSoft, marginTop: 2 }}>{f.note}</div>}
                </div>
                {f.tone === 'danger' && <div style={{ width: 8, height: 8, borderRadius: '50%', background: '#c73a1a' }}/>}
                {f.tone === 'warm' && <div style={{ width: 8, height: 8, borderRadius: '50%', background: tokens.emberMid }}/>}
              </div>
            </Card>
          ))}
        </div>

        <div style={{ height: 20 }}/>
      </div>
    </div>
  );
}

// ─── 4. PPG live reading ─────────────────────────────────────
function PPGScreen({ tokens, go }) {
  const [phase, setPhase] = useState2('live'); // live | done
  const [bpm, setBpm] = useState2(86);
  const [hrv, setHrv] = useState2(42);
  const [progress, setProgress] = useState2(0);
  const waveRef = useRef2(null);

  useEffect2(() => {
    const id = setInterval(() => {
      setBpm(b => Math.max(70, Math.min(100, b + (Math.random() - 0.5) * 3)));
      setHrv(h => Math.max(20, Math.min(80, h + (Math.random() - 0.5) * 4)));
      setProgress(p => p < 100 ? p + 2 : (setPhase('done'), 100));
    }, 400);
    return () => clearInterval(id);
  }, []);

  // Waveform ticks
  const waveData = Array.from({length: 40}, (_,i) => 50 + Math.sin(i * 0.8) * 30 + (i%5===0 ? 20 : 0) + Math.random()*10);

  return (
    <div style={{ background: tokens.inkDark, minHeight: '100%', color: '#fff5e6', fontFamily: tokens.fontSans }}>
      <div style={{ padding: '16px 20px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: '#fff5e6cc' }}>
          <span onClick={() => go('home')} style={{ cursor: 'pointer', fontSize: 18 }}>←</span>
          <span style={{ fontFamily: tokens.fontMono, fontSize: 11, letterSpacing: 1.5, textTransform: 'uppercase' }}>Pulse check</span>
        </div>

        <div style={{ display: 'flex', justifyContent: 'center', marginTop: 30 }}>
          <Flame score={Math.max(30, hrv + 20)} size={180} palette={tokens.flamePalette} variant={tokens.flameVariant} label={false}/>
        </div>

        <div style={{ textAlign: 'center', marginTop: 20 }}>
          <div style={{ fontSize: 80, fontFamily: tokens.fontDisplay, fontStyle: 'italic', lineHeight: 1, fontWeight: 500, color: '#ffd36b' }}>
            {Math.round(bpm)}
          </div>
          <div style={{ fontSize: 13, color: '#fff5e6aa', fontFamily: tokens.fontMono, letterSpacing: 2, textTransform: 'uppercase', marginTop: 4 }}>
            bpm · live from Animo band
          </div>
        </div>

        {/* Waveform */}
        <div style={{
          marginTop: 30, background: 'rgba(255,230,180,0.05)',
          borderRadius: 16, padding: 16,
          border: '1px solid rgba(255,230,180,0.08)',
        }}>
          <div style={{ fontSize: 11, color: '#fff5e6aa', fontFamily: tokens.fontMono, letterSpacing: 1.5, textTransform: 'uppercase', marginBottom: 10 }}>PPG waveform</div>
          <svg width="100%" height="80" viewBox="0 0 400 80" preserveAspectRatio="none">
            <polyline
              points={waveData.map((v,i) => `${i*10},${80-v}`).join(' ')}
              stroke="#ffd36b" strokeWidth="2" fill="none" strokeLinecap="round"
            />
            <polyline
              points={waveData.map((v,i) => `${i*10},${80-v}`).join(' ')}
              stroke="#ff9a3c" strokeWidth="6" fill="none" strokeLinecap="round" opacity="0.3"
              style={{ filter: 'blur(3px)' }}
            />
          </svg>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12, marginTop: 16 }}>
          {[
            { k: 'HRV', v: Math.round(hrv), u: 'ms' },
            { k: 'Resp', v: 18, u: '/min' },
          ].map(m => (
            <div key={m.k} style={{
              background: 'rgba(255,230,180,0.05)', borderRadius: 14, padding: 14,
              border: '1px solid rgba(255,230,180,0.08)',
            }}>
              <div style={{ fontSize: 11, color: '#fff5e6aa', fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase' }}>{m.k}</div>
              <div style={{ display: 'flex', alignItems: 'baseline', gap: 6 }}>
                <div style={{ fontSize: 30, fontFamily: tokens.fontDisplay, fontStyle: 'italic', color: '#ffd36b', fontWeight: 500 }}>{m.v}</div>
                <div style={{ fontSize: 12, color: '#fff5e6aa' }}>{m.u}</div>
              </div>
            </div>
          ))}
        </div>

        {/* Progress */}
        <div style={{ marginTop: 24 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12, color: '#fff5e6aa', fontFamily: tokens.fontMono, letterSpacing: 1, marginBottom: 8 }}>
            <span>{phase === 'done' ? 'READING COMPLETE' : 'CHECK-IN · 30s'}</span>
            <span>{progress}%</span>
          </div>
          <div style={{ height: 3, background: 'rgba(255,230,180,0.1)', borderRadius: 2, overflow: 'hidden' }}>
            <div style={{ width: `${progress}%`, height: '100%', background: 'linear-gradient(90deg, #e0521c, #ffd36b)', transition: 'width 0.4s' }}/>
          </div>
        </div>

        <button onClick={() => go('home')} style={{
          ...btnStyle(tokens, 'primary'),
          background: '#ffd36b', color: tokens.inkDark,
          width: '100%', marginTop: 24,
        }}>
          {phase === 'done' ? 'Save reading' : 'Reading…'}
        </button>
      </div>
    </div>
  );
}

Object.assign(window, { HomeScreen, PersonalScreen, PPGScreen });
