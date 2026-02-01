package com.yourapp.watchbridge.rtc

import android.content.Context
import android.media.AudioManager
import org.webrtc.*

class RtcClient(
    private val context: Context,
    private val httpSignaling: HttpSignaling
) {
    private var factory: PeerConnectionFactory? = null
    private var peer: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var audioTrack: AudioTrack? = null
    private var eglBase: EglBase? = null

    fun start(offerUrl: String, onState: (String) -> Unit) {
        if (peer != null) return

        // Force VoIP/call routing
        val am = context.getSystemService(AudioManager::class.java)
        am.mode = AudioManager.MODE_IN_COMMUNICATION

        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(context).createInitializationOptions()
        )

        eglBase = EglBase.create()

        val adm = JavaAudioDeviceModule.builder(context)
            .setUseHardwareAcousticEchoCanceler(true)
            .setUseHardwareNoiseSuppressor(true)
            .createAudioDeviceModule()

        factory = PeerConnectionFactory.builder()
            .setAudioDeviceModule(adm)
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase!!.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase!!.eglBaseContext))
            .createPeerConnectionFactory()

        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        peer = factory!!.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState) {}
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) { onState("ICE: $state") }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) { onState("ICE gather: $state") }
            override fun onIceCandidate(candidate: IceCandidate) {}
            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) {}
            override fun onAddStream(stream: MediaStream) {}
            override fun onRemoveStream(stream: MediaStream) {}
            override fun onDataChannel(dc: DataChannel) {}
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: RtpReceiver, streams: Array<out MediaStream>) {
                val t = receiver.track()
                if (t != null && t.kind() == "audio") onState("Remote audio track added")
            }
        })

        val constraints = MediaConstraints()
        constraints.mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
        constraints.mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
        constraints.mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))

        audioSource = factory!!.createAudioSource(constraints)
        audioTrack = factory!!.createAudioTrack("local_audio", audioSource)
        peer!!.addTrack(audioTrack, listOf("stream0"))

        val offerConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
        }

        onState("Creating offer…")
        peer!!.createOffer(object : SdpObserver {
            override fun onCreateSuccess(sdp: SessionDescription) {
                peer!!.setLocalDescription(object : SdpObserver {
                    override fun onSetSuccess() {
                        onState("Local SDP set; sending…")
                        try {
                            val answerSdp = httpSignaling.sendOffer(offerUrl, sdp.description)
                            val answer = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
                            peer!!.setRemoteDescription(object : SdpObserver {
                                override fun onSetSuccess() { onState("Remote SDP set (connected)") }
                                override fun onSetFailure(err: String?) { onState("setRemote fail: $err") }
                                override fun onCreateSuccess(p0: SessionDescription?) {}
                                override fun onCreateFailure(p0: String?) {}
                            }, answer)
                        } catch (e: Exception) {
                            onState("Offer send failed: ${e.message}")
                        }
                    }
                    override fun onSetFailure(err: String?) { onState("setLocal fail: $err") }
                    override fun onCreateSuccess(p0: SessionDescription?) {}
                    override fun onCreateFailure(p0: String?) {}
                }, sdp)
            }
            override fun onCreateFailure(err: String) { onState("createOffer fail: $err") }
            override fun onSetSuccess() {}
            override fun onSetFailure(p0: String?) {}
        }, offerConstraints)
    }

    fun stop() {
        try { audioTrack?.dispose() } catch (_: Exception) {}
        try { audioSource?.dispose() } catch (_: Exception) {}
        try { peer?.close(); peer?.dispose() } catch (_: Exception) {}
        try { factory?.dispose() } catch (_: Exception) {}
        try { eglBase?.release() } catch (_: Exception) {}
        audioTrack = null; audioSource = null; peer = null; factory = null; eglBase = null

        val am = context.getSystemService(AudioManager::class.java)
        am.mode = AudioManager.MODE_NORMAL
    }

    interface HttpSignaling {
        fun sendOffer(offerUrl: String, sdpOffer: String): String
    }
}
