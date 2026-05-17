package com.animo.data.api

/**
 * Hardcoded backend wiring for the report-alignment slice.
 *
 * There is no real auth yet, so every upload goes under one fixed demo nurse
 * on one fixed demo shift — the same IDs the backend seeds (see
 * backend/app/config.py and backend/migrations/002_seed_demo_shift.sql).
 */
object BackendConfig {

    /**
     * Backend base URL. MUST end with a trailing slash.
     *
     *  - Android emulator:  http://10.0.2.2:8000/  (10.0.2.2 == host machine)
     *  - Physical phone:    http://<dev-machine-LAN-IP>:8000/
     *                       e.g. http://192.168.1.42:8000/
     *
     * The nurse demo runs on a physical phone (real Polar sensor), so set this
     * to the laptop's LAN IP beforehand and run the backend with
     * `uvicorn app.main:app --host 0.0.0.0 --port 8000` so the phone can reach it.
     */
    const val BASE_URL = "http://10.0.2.2:8000/"

    /** Fixed demo nurse — mirrors DEMO_USER_ID in the backend. */
    const val DEMO_USER_ID = "00000000-0000-0000-0000-000000000001"

    /** Demo shift. The backend accepts the alias "demo" for the seeded shift. */
    const val DEMO_SHIFT_ID = "demo"

    /** How often a computed HRV/stress window is uploaded while streaming. */
    const val UPLOAD_INTERVAL_MS = 15_000L
}
