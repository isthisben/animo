// Team, Interventions, Notifications screens

// ─── 5. Team / Shift ────────────────────────────────────────
function TeamScreen({ tokens, go, state }) {
  const team = state.team || [
    { n: 'Maya K.', r: 'Triage', s: 81, yrs: 4 },
    { n: 'Jonah P.', r: 'Trauma 2', s: 45, yrs: 2, flag: true },
    { n: 'Ana R.', r: 'Peds', s: 72, yrs: 6 },
    { n: 'Dev S.', r: 'Charge RN', s: 58, yrs: 9 },
    { n: 'Emma (you)', r: 'Trauma 1', s: 62, yrs: 3, me: true },
    { n: 'Tomás F.', r: 'Triage', s: 74, yrs: 1 },
    { n: 'Priya B.', r: 'Trauma 3', s: 69, yrs: 5 },
    { n: 'Lani O.', r: 'Resus', s: 88, yrs: 7 },
    { n: 'Sam W.', r: 'Peds', s: 52, yrs: 2 },
    { n: 'Kai M.', r: 'Triage', s: 77, yrs: 3 },
    { n: 'Reni A.', r: 'Charge aux', s: 66, yrs: 4 },
    { n: 'Zoe L.', r: 'Resus', s: 70, yrs: 6 },
  ];
  const teamAvg = Math.round(team.reduce((a,b) => a + b.s, 0) / team.length);

  return (
    <div style={{ background: tokens.bgWarm, minHeight: '100%', fontFamily: tokens.fontSans, color: tokens.ink }}>
      <div style={{ padding: '16px 20px 8px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: tokens.inkSoft }}>
          <span onClick={() => go('home')} style={{ cursor: 'pointer', fontSize: 18 }}>←</span>
          <span style={{ fontFamily: tokens.fontMono, fontSize: 11, letterSpacing: 1.5, textTransform: 'uppercase' }}>Shift · ER 4B · night</span>
        </div>
      </div>

      {/* Collective Fire (big) */}
      <div style={{ padding: '0 20px' }}>
        <Card tokens={tokens} style={{ padding: 0, overflow: 'hidden' }}>
          <div style={{
            background: `radial-gradient(ellipse at 50% 100%, ${tokens.emberGlow} 0%, ${tokens.card} 80%)`,
            padding: '16px 16px 8px',
            position: 'relative',
          }}>
            <div style={{ display: 'flex', justifyContent: 'center' }}>
              <Flame score={teamAvg} size={200} palette={tokens.flamePalette} variant={tokens.flameVariant} label={false}/>
            </div>
            <div style={{ textAlign: 'center', marginTop: -20, paddingBottom: 8 }}>
              <div style={{ fontSize: 52, fontFamily: tokens.fontDisplay, fontStyle: 'italic', color: tokens.emberDeep, lineHeight: 1, fontWeight: 500 }}>{teamAvg}</div>
              <div style={{ fontSize: 13, color: tokens.inkSoft, marginTop: 4 }}>
                Shift fire · {team.filter(p=>p.s>=50).length} steady · {team.filter(p=>p.s<50).length} needs kindling
              </div>
            </div>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', borderTop: `1px solid ${tokens.hairline}` }}>
            {[
              { k: 'Fuel', v: '71%', d: 'Sleep + rest' },
              { k: 'Oxygen', v: '68%', d: 'HRV + breath' },
              { k: 'Heat', v: '82%', d: 'Connection' },
            ].map((m,i,a) => (
              <div key={m.k} style={{
                padding: '12px 10px', textAlign: 'center',
                borderRight: i < a.length - 1 ? `1px solid ${tokens.hairline}` : 'none',
              }}>
                <div style={{ fontSize: 11, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase' }}>{m.k}</div>
                <div style={{ fontSize: 22, fontFamily: tokens.fontDisplay, fontStyle: 'italic', color: tokens.emberDeep, fontWeight: 500 }}>{m.v}</div>
                <div style={{ fontSize: 11, color: tokens.inkSoft }}>{m.d}</div>
              </div>
            ))}
          </div>
        </Card>
      </div>

      {/* Mantle view — small flames grid */}
      <div style={{ padding: '16px 20px 8px' }}>
        <SectionLabel tokens={tokens}>The mantle · 12 nurses tending</SectionLabel>
        <Card tokens={tokens} style={{ padding: 12 }}>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 8 }}>
            {team.map((p, i) => (
              <div key={i} style={{
                padding: 8, borderRadius: 10,
                background: p.me ? tokens.emberGlow : 'transparent',
                border: p.flag ? `1px dashed #c73a1a` : `1px solid ${tokens.hairline}`,
                textAlign: 'center', position: 'relative',
              }}>
                {p.flag && <div style={{ position: 'absolute', top: 4, right: 4, width: 6, height: 6, borderRadius: '50%', background: '#c73a1a' }}/>}
                <div style={{ display: 'flex', justifyContent: 'center' }}>
                  <MiniFlame score={p.s} size={26} palette={tokens.flamePalette}/>
                </div>
                <div style={{ fontSize: 10, fontWeight: 500, marginTop: 4, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{p.n.split(' ')[0]}</div>
                <div style={{ fontSize: 9, color: tokens.inkSoft, fontFamily: tokens.fontMono }}>{p.s}</div>
              </div>
            ))}
          </div>
        </Card>
      </div>

      {/* Low-ember alerts */}
      <div style={{ padding: '0 20px 20px' }}>
        <SectionLabel tokens={tokens}>Needs kindling</SectionLabel>
        {team.filter(p => p.s < 60 && !p.me).map((p, i) => (
          <Card key={i} tokens={tokens} style={{ marginBottom: 8, display: 'flex', alignItems: 'center', gap: 12 }}>
            <MiniFlame score={p.s} size={32} palette={tokens.flamePalette}/>
            <div style={{ flex: 1 }}>
              <div style={{ fontWeight: 500 }}>{p.n}</div>
              <div style={{ fontSize: 12, color: tokens.inkSoft }}>{p.r} · ember {p.s}</div>
            </div>
            <button style={{ ...btnStyle(tokens, 'ghost'), padding: '8px 12px', fontSize: 12 }}>Send ember</button>
          </Card>
        ))}
      </div>
    </div>
  );
}

// ─── 6. Interventions — a library + inline breathing ─────────
function InterventionScreen({ tokens, go, state, setState }) {
  const [active, setActive] = useState2(null);

  const items = [
    { id: 'breathe', t: 'Box breathing', d: '2 min · 4-4-4-4 pattern', tag: 'Breath', mins: 2 },
    { id: 'micro', t: 'Micro-break', d: "2 min off your feet, eyes closed", tag: 'Rest', mins: 2 },
    { id: 'ground', t: '5-4-3-2-1 grounding', d: "Anchor to the room with your senses", tag: 'Ground', mins: 3 },
    { id: 'hydrate', t: 'Hydration nudge', d: 'Refill your bottle · last sip 2h ago', tag: 'Body', mins: 1 },
    { id: 'peer', t: 'Peer check-in', d: "Send an 'ember' to a teammate", tag: 'Connect', mins: 1 },
    { id: 'log', t: 'Log a hard moment', d: "Write or voice-note it. It doesn't have to be polished.", tag: 'Reflect', mins: 3 },
    { id: 'handoff', t: 'Suggest a handoff', d: "Flag to charge that you need 10 min", tag: 'Advocate', mins: 1 },
  ];

  if (active === 'breathe') return <BreathingExercise tokens={tokens} onDone={() => setActive(null)} go={go}/>;

  return (
    <div style={{ background: tokens.bgWarm, minHeight: '100%', fontFamily: tokens.fontSans, color: tokens.ink }}>
      <div style={{ padding: '16px 20px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: tokens.inkSoft }}>
          <span onClick={() => go('home')} style={{ cursor: 'pointer', fontSize: 18 }}>←</span>
          <span style={{ fontFamily: tokens.fontMono, fontSize: 11, letterSpacing: 1.5, textTransform: 'uppercase' }}>Kindling</span>
        </div>
        <h1 style={{ ...h2Style(tokens), fontSize: 34, marginTop: 12 }}>Feed the fire.</h1>
        <p style={{ color: tokens.inkSoft, lineHeight: 1.5, marginTop: -4 }}>
          Small acts keep your ember bright. Pick one. No streaks, no scores — just tending.
        </p>

        <div style={{ marginTop: 16 }}>
          {items.map((it, i) => (
            <Card key={it.id} tokens={tokens} onClick={() => it.id === 'breathe' ? setActive('breathe') : null}
                  style={{ marginBottom: 8, display: 'flex', alignItems: 'center', gap: 12 }}>
              <div style={{
                width: 44, height: 44, borderRadius: 12, flexShrink: 0,
                background: tokens.emberGlow,
                display: 'flex', alignItems: 'center', justifyContent: 'center',
              }}>
                <MiniFlame score={40 + i * 8} size={24} palette={tokens.flamePalette}/>
              </div>
              <div style={{ flex: 1 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <span style={{ fontWeight: 500 }}>{it.t}</span>
                  <span style={{ fontSize: 10, color: tokens.inkSoft, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase' }}>· {it.tag}</span>
                </div>
                <div style={{ fontSize: 13, color: tokens.inkSoft, marginTop: 2 }}>{it.d}</div>
              </div>
              <div style={{ fontSize: 12, color: tokens.inkSoft, fontFamily: tokens.fontMono }}>{it.mins} min</div>
            </Card>
          ))}
        </div>
        <div style={{ height: 20 }}/>
      </div>
    </div>
  );
}

function BreathingExercise({ tokens, onDone, go }) {
  const [sec, setSec] = useState2(0);
  const total = 120;
  useEffect2(() => {
    const id = setInterval(() => setSec(s => s + 1), 1000);
    return () => clearInterval(id);
  }, []);
  const phase = sec % 16;
  const phaseName = phase < 4 ? 'Breathe in' : phase < 8 ? 'Hold' : phase < 12 ? 'Breathe out' : 'Hold';
  const scale = phase < 4 ? 1 + (phase / 4) * 0.5
              : phase < 8 ? 1.5
              : phase < 12 ? 1.5 - ((phase - 8) / 4) * 0.5
              : 1;
  const score = Math.min(100, 40 + sec * 0.5);

  return (
    <div style={{ background: tokens.inkDark, minHeight: '100%', color: '#fff5e6', fontFamily: tokens.fontSans, display: 'flex', flexDirection: 'column' }}>
      <div style={{ padding: '16px 20px' }}>
        <div onClick={onDone} style={{ cursor: 'pointer', color: '#fff5e6aa', fontSize: 18 }}>✕</div>
      </div>
      <div style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center' }}>
        <div style={{ fontSize: 12, color: '#fff5e6aa', fontFamily: tokens.fontMono, letterSpacing: 2, textTransform: 'uppercase', marginBottom: 12 }}>
          Box breathing · 4-4-4-4
        </div>
        <div style={{ transform: `scale(${scale})`, transition: 'transform 1s ease-in-out' }}>
          <Flame score={score} size={220} palette={tokens.flamePalette} variant={tokens.flameVariant} label={false}/>
        </div>
        <div style={{ fontFamily: tokens.fontDisplay, fontStyle: 'italic', fontSize: 44, color: '#ffd36b', marginTop: 24, fontWeight: 500 }}>{phaseName}</div>
        <div style={{ fontSize: 14, color: '#fff5e6aa', marginTop: 8, fontFamily: tokens.fontMono, letterSpacing: 1 }}>
          {Math.max(0, total - sec)}s remaining
        </div>
      </div>
      <div style={{ padding: 20 }}>
        <button onClick={onDone} style={{ ...btnStyle(tokens, 'primary'), background: '#ffd36b', color: tokens.inkDark, width: '100%' }}>
          End · save +{Math.round(sec*0.2)} HRV boost
        </button>
      </div>
    </div>
  );
}

// ─── 7. Notifications ────────────────────────────────────────
function NotificationsScreen({ tokens, go }) {
  const notes = [
    { icon: '◐', t: 'Your HRV dipped below baseline', d: 'A 2-min breath can bring it back', ts: 'just now', tone: 'warm', cta: 'Breathe' },
    { icon: '◈', t: 'Jonah sent you an ember', d: '"Thinking of you. Got your back on Bed 7."', ts: '6 min ago', tone: 'warm' },
    { icon: '◔', t: 'Shift fire holding at 71', d: 'The team is steady. Nice work tonight.', ts: '28 min ago', tone: 'neutral' },
    { icon: '◕', t: 'Hydration reminder', d: "Last sip was 2h ago. There's water at the station.", ts: '40 min ago', tone: 'neutral' },
    { icon: '◒', t: 'Fireplace updated', d: 'Physical Hearth on 4B is at steady glow.', ts: '1h ago', tone: 'neutral' },
    { icon: '◓', t: 'Sleep window opens at 08:00', d: '5.2h last night · aim for 7h today', ts: 'earlier', tone: 'warm' },
  ];
  return (
    <div style={{ background: tokens.bgWarm, minHeight: '100%', fontFamily: tokens.fontSans, color: tokens.ink }}>
      <div style={{ padding: '16px 20px' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, color: tokens.inkSoft }}>
          <span onClick={() => go('home')} style={{ cursor: 'pointer', fontSize: 18 }}>←</span>
          <span style={{ fontFamily: tokens.fontMono, fontSize: 11, letterSpacing: 1.5, textTransform: 'uppercase' }}>Signals</span>
        </div>
        <h1 style={{ ...h2Style(tokens), fontSize: 34, marginTop: 12 }}>What the fire noticed.</h1>

        <div style={{ marginTop: 14 }}>
          {notes.map((n, i) => (
            <Card key={i} tokens={tokens} style={{ marginBottom: 8 }}>
              <div style={{ display: 'flex', gap: 12 }}>
                <div style={{
                  width: 36, height: 36, borderRadius: 10, flexShrink: 0,
                  background: n.tone === 'warm' ? tokens.emberGlow : tokens.chipNeutralBg,
                  color: tokens.emberDeep,
                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                  fontSize: 18,
                }}>{n.icon}</div>
                <div style={{ flex: 1 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline' }}>
                    <div style={{ fontWeight: 500 }}>{n.t}</div>
                    <div style={{ fontSize: 11, color: tokens.inkSoft, fontFamily: tokens.fontMono }}>{n.ts}</div>
                  </div>
                  <div style={{ fontSize: 13, color: tokens.inkSoft, marginTop: 2 }}>{n.d}</div>
                  {n.cta && (
                    <button onClick={() => go('intervention')} style={{ ...btnStyle(tokens, 'ghost'), padding: '6px 12px', fontSize: 12, marginTop: 10 }}>{n.cta}</button>
                  )}
                </div>
              </div>
            </Card>
          ))}
        </div>
        <div style={{ height: 20 }}/>
      </div>
    </div>
  );
}

// ─── Tab bar ─────────────────────────────────────────────────
function TabBar({ current, go, tokens }) {
  const tabs = [
    { id: 'home', label: 'Hearth', glyph: '◉' },
    { id: 'team', label: 'Shift', glyph: '◎' },
    { id: 'intervention', label: 'Tend', glyph: '◐' },
    { id: 'notifications', label: 'Signals', glyph: '◔' },
    { id: 'personal', label: 'Me', glyph: '◆' },
  ];
  return (
    <div style={{
      display: 'flex', background: tokens.card,
      borderTop: `1px solid ${tokens.hairline}`,
      paddingBottom: 4,
    }}>
      {tabs.map(t => {
        const active = current === t.id;
        return (
          <div key={t.id} onClick={() => go(t.id)} style={{
            flex: 1, padding: '10px 4px 8px', textAlign: 'center',
            cursor: 'pointer', color: active ? tokens.emberDeep : tokens.inkSoft,
          }}>
            <div style={{ fontSize: 18, lineHeight: 1 }}>{t.glyph}</div>
            <div style={{ fontSize: 10, marginTop: 4, fontFamily: tokens.fontMono, letterSpacing: 1, textTransform: 'uppercase', fontWeight: active ? 600 : 400 }}>{t.label}</div>
          </div>
        );
      })}
    </div>
  );
}

Object.assign(window, { TeamScreen, InterventionScreen, BreathingExercise, NotificationsScreen, TabBar });
