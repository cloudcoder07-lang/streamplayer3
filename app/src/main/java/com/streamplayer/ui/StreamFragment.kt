package com.streamplayer.ui

import android.app.Activity
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.view.*
import android.widget.SeekBar
import androidx.fragment.app.Fragment
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.streamplayer.R
import com.streamplayer.databinding.FragmentStreamBinding

class StreamFragment : Fragment() {

    private var _binding: FragmentStreamBinding? = null
    private val binding get() = _binding!!
    private var player: ExoPlayer? = null
    private var isFullscreen = false
    private lateinit var audioManager: AudioManager

    private var originalHeight = 0
    private var originalWidth = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStreamBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Keep screen awake during playback
        requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        audioManager = requireContext().getSystemService(AudioManager::class.java)
        initPlayer()

        binding.playButton.setOnClickListener {
            val url = binding.urlInput.text.toString().trim()
            if (url.isNotEmpty()) playStream(url)
        }

        setupVolumeSlider()

        binding.fullscreenButton.setOnClickListener {
            toggleFullscreen(requireActivity())
        }
    }

    private fun initPlayer() {
        if (player == null) {
            player = ExoPlayer.Builder(requireContext()).build()
            binding.playerView.player = player
            binding.playerView.controllerShowTimeoutMs = 3000
            binding.playerView.setControllerVisibilityListener(
                PlayerView.ControllerVisibilityListener {
                    // Handle controller visibility if needed
                }
            )
        }
    }

    private fun playStream(url: String) {
        val mediaItem = MediaItem.fromUri(Uri.parse(url))
        player?.apply {
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true
        }
    }

    private fun setupVolumeSlider() {
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        binding.volumeSeek.progress = (currentVolume * 100) / maxVolume

        binding.volumeSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val volume = (progress * maxVolume) / 100
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    private fun toggleFullscreen(activity: Activity) {
        val playerView = binding.playerView
        val window = activity.window

        val params = playerView.layoutParams

        if (!isFullscreen) {
            // Save current dimensions
            originalHeight = params.height
            originalWidth = params.width

            // Make playerView fill the screen
            params.width = ViewGroup.LayoutParams.MATCH_PARENT
            params.height = ViewGroup.LayoutParams.MATCH_PARENT
            playerView.layoutParams = params

            hideSystemUi(window)

            binding.fullscreenButton.icon =
                requireContext().getDrawable(R.drawable.ic_fullscreen_exit)
            isFullscreen = true
        } else {
            // Restore original layout
            params.width = originalWidth
            params.height = originalHeight
            playerView.layoutParams = params

            showSystemUi(window)

            binding.fullscreenButton.icon =
                requireContext().getDrawable(R.drawable.ic_fullscreen)
            isFullscreen = false
        }
    }

    private fun hideSystemUi(window: Window) {
        window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        val decorView = window.decorView
        decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                )
        (activity as? androidx.appcompat.app.AppCompatActivity)?.supportActionBar?.hide()
    }

    private fun showSystemUi(window: Window) {
        window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        val decorView = window.decorView
        decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        (activity as? androidx.appcompat.app.AppCompatActivity)?.supportActionBar?.show()
    }

    override fun onResume() {
        super.onResume()
        player?.playWhenReady = true
    }

    override fun onPause() {
        super.onPause()
        player?.pause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        player?.release()
        player = null
        _binding = null
    }
}
