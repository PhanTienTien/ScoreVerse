"use client";

import { useState, useRef, useEffect } from "react";
import { Play, Pause, Volume2, VolumeX, AlertCircle } from "lucide-react";

interface AudioPreviewPlayerProps {
  src: string;
  title: string;
  label?: string;
}

export function AudioPreviewPlayer({ src, title, label = "Preview" }: AudioPreviewPlayerProps) {
  const audioRef = useRef<HTMLAudioElement>(null);
  const [playing, setPlaying]       = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const [duration, setDuration]     = useState(0);
  const [muted, setMuted]           = useState(false);
  const [loadError, setLoadError]   = useState(false);

  // Reset + reload when src changes (e.g. switching variants)
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;
    setPlaying(false);
    setCurrentTime(0);
    setDuration(0);
    setLoadError(false);
    audio.load();
  }, [src]);

  // Attach playback event listeners once
  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;
    const onTimeUpdate  = () => setCurrentTime(audio.currentTime);
    const onDuration    = () => setDuration(audio.duration);
    const onEnded       = () => setPlaying(false);
    const onError       = () => { setLoadError(true); setPlaying(false); };
    audio.addEventListener("timeupdate",    onTimeUpdate);
    audio.addEventListener("durationchange", onDuration);
    audio.addEventListener("ended",         onEnded);
    audio.addEventListener("error",         onError);
    return () => {
      audio.removeEventListener("timeupdate",    onTimeUpdate);
      audio.removeEventListener("durationchange", onDuration);
      audio.removeEventListener("ended",         onEnded);
      audio.removeEventListener("error",         onError);
    };
  }, []);

  const togglePlay = () => {
    const audio = audioRef.current;
    if (!audio || loadError) return;
    if (playing) {
      audio.pause();
      setPlaying(false);
    } else {
      audio.play()
        .then(() => setPlaying(true))
        .catch(() => { setLoadError(true); setPlaying(false); });
    }
  };

  const formatTime = (s: number) => {
    if (!isFinite(s)) return "0:00";
    const m   = Math.floor(s / 60);
    const sec = Math.floor(s % 60);
    return `${m}:${sec.toString().padStart(2, "0")}`;
  };

  const progress = duration > 0 ? (currentTime / duration) * 100 : 0;

  return (
    <div className="flex flex-col gap-3">
      <audio ref={audioRef} src={src} preload="metadata" />

      <div className="flex items-center gap-3">
        <button
          onClick={togglePlay}
          disabled={loadError}
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-brand-600 text-white hover:bg-brand-700 transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
        >
          {loadError
            ? <AlertCircle className="h-4 w-4" />
            : playing
            ? <Pause className="h-4 w-4" />
            : <Play className="h-4 w-4 ml-0.5" />}
        </button>

        <div className="flex-1 min-w-0">
          <p className="text-sm font-medium text-gray-900 truncate">{title}</p>
          {loadError
            ? <p className="text-xs text-red-500 mt-0.5">Không thể tải audio</p>
            : <p className="text-xs text-brand-600 mt-0.5">{label}</p>}
        </div>

        <div className="flex items-center gap-2 shrink-0">
          <button
            onClick={() => {
              const next = !muted;
              setMuted(next);
              if (audioRef.current) audioRef.current.muted = next;
            }}
            className="text-gray-400 hover:text-gray-600"
          >
            {muted ? <VolumeX className="h-4 w-4" /> : <Volume2 className="h-4 w-4" />}
          </button>
        </div>
      </div>

      {/* Progress bar */}
      <div className="flex items-center gap-2 text-xs text-gray-400">
        <span>{formatTime(currentTime)}</span>
        <div
          className="relative flex-1 h-1.5 rounded-full bg-gray-200 cursor-pointer"
          onClick={(e) => {
            const rect = e.currentTarget.getBoundingClientRect();
            const x = (e.clientX - rect.left) / rect.width;
            if (audioRef.current && isFinite(duration)) {
              audioRef.current.currentTime = x * duration;
            }
          }}
        >
          <div
            className="absolute inset-y-0 left-0 rounded-full bg-brand-500 transition-all"
            style={{ width: `${progress}%` }}
          />
        </div>
        <span>{formatTime(duration)}</span>
      </div>
    </div>
  );
}
