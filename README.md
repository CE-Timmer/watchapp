# WatchBridge (Android)

A minimal Android app to store:
- AI server URL + API key
- Home Assistant URL + Long-Lived Access Token

And:
- Push a test sensor into Home Assistant via REST
- Run a foreground "bridge" service intended to receive audio chunks (e.g., from a connector app) and forward them to your server.

## Home Assistant REST
It uses: POST {HA_BASE}/api/states/<entity_id> with Authorization: Bearer <token>

## Settings Provider
Exposes a read-only ContentProvider:
content://com.yourapp.watchbridge.settings/settings

Columns:
- server_base_url
- server_api_key
- ha_base_url
- ha_token


## Assistant API
Default base URL is https://ai-api.cetimmer-web.nl (override in settings).
Uses:
- POST /chat (message, use_web)
- POST /tts (text, language)
Authorization: Bearer <token> if provided.

## WebRTC (server as peer)
Start RTC in the app to keep the phone in "call audio" mode.
Server must provide an offer/answer endpoint:

POST /rtc/offer
Request: { "sdp": "<offer sdp>" }
Response: { "sdp": "<answer sdp>" }  (or raw SDP string)


## Chat+TTS JSON
This build uses POST /chat_tts_json to get both answer text and audio_b64 (WAV base64) in one call.
