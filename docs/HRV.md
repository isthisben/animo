# HRV Science & Stress Scoring

**Last updated:** 2026-04-18

---

## What is HRV?

Heart Rate Variability (HRV) measures the variation in time intervals between consecutive heartbeats (R-R intervals or PPI — pulse-to-pulse intervals). Higher variability = healthier autonomic nervous system. Lower variability = more stress, less recovery.

---

## Key Metrics We Calculate

### RMSSD (Root Mean Square of Successive Differences)
- **What:** Square root of the mean of squared differences between adjacent PPI intervals
- **Why:** Most validated short-term metric for parasympathetic (vagal) activity
- **Formula:**
  ```
  diffs = [ppi[i+1] - ppi[i] for i in 0..n-1]
  RMSSD = sqrt(mean(diffs²))
  ```
- **Interpretation:** Higher RMSSD = more parasympathetic activity = more relaxed
- **Typical range:** 20-80ms (varies hugely between individuals, hence baseline-relative scoring)

### SDNN (Standard Deviation of NN Intervals)
- **What:** Standard deviation of all PPI intervals in the window
- **Why:** Reflects overall autonomic nervous system activity
- **Formula:** `SDNN = std(ppi_intervals)`
- **Note:** More meaningful over longer windows (5+ min). Our 2-min window gives a rough estimate.

### Mean HR
- **Derived from:** `60000 / mean(ppi_intervals)`
- **Display value:** updated every ~5 seconds from the Polar SDK's HR algorithm

---

## Stress Score Formula

```
score = clamp(0, 100, 50 + (baseline_rmssd - current_rmssd) / baseline_std * 25)
```

### How it works:
- `baseline_rmssd`: the individual's average RMSSD at rest (currently hardcoded: 40ms)
- `baseline_std`: standard deviation of their baseline measurements (currently hardcoded: 12ms)
- Score of 50 = exactly at baseline
- Each standard deviation below baseline adds 25 points
- Each standard deviation above baseline subtracts 25 points
- Clamped to 0-100

### Score ranges:
| Score | Level        | Meaning                                    |
|-------|--------------|--------------------------------------------|
| 0-30  | Relaxed      | Parasympathetic dominant, good recovery     |
| 30-55 | Moderate     | Normal working state                        |
| 55-75 | Stressed     | Sympathetic activation, consider a break    |
| 75-100| Very stressed| Sustained fight-or-flight, break needed     |

### Why baseline-relative?
A 25-year-old athlete might have a resting RMSSD of 80ms. A 55-year-old nurse might have 25ms. Using absolute thresholds would permanently label the older nurse as "stressed." Baseline-relative scoring means everyone's personal normal = score of 50.

---

## Data Quality

### PPI Filtering
- The Polar Verity Sense provides a `blockerBit` flag on each PPI sample
- `blockerBit = true` → motion artifact detected, sample unreliable
- We skip samples where `blockerBit = true` in HrvCalculator
- Don't rely on `skinContactStatus` — it's unreliable on the Verity Sense

### Window Size
- Current: **2 minutes** rolling window
- Research supports 1-5 minute windows for RMSSD
- Shorter = more responsive but noisier
- Longer = more stable but slower to reflect changes
- We chose 2 min as a balance between responsiveness and reliability

### Minimum Samples
- We require at least **4 PPI samples** before computing any HRV metric
- At a typical HR of 70bpm, that's ~3.5 seconds of data
- In practice, the 25-second PPI warmup delay means the first batch arrives with 20-30 samples

---

## Future Improvements

- [ ] Per-user baseline calibration from first week of data
- [ ] Baevsky's Stress Index (SI) as complementary metric: `SI = AMo / (2 * Mo * MxDMn)`
- [ ] Frequency domain analysis (LF/HF ratio) — requires longer windows (5+ min)
- [ ] Time-of-day normalization (HRV naturally dips in afternoon)
- [ ] Trend detection: alert when stress is sustained for >30 min

---

## References

- Shaffer & Ginsberg (2017) — "An Overview of Heart Rate Variability Metrics and Norms"
- Task Force of ESC/NASPE (1996) — "Heart rate variability: standards of measurement"
- Polar Verity Sense whitepaper — optical PPG accuracy vs chest strap
