import os
import subprocess
from pathlib import Path
from playwright.sync_api import sync_playwright
import imageio_ffmpeg

ROOT = Path("/Users/aselahemantha/StudioProjects/Lumi")
OUT_DIR = ROOT / "brag-output"
WORK_DIR = OUT_DIR / "work"
COMP_DIR = OUT_DIR / "composition"
HTML_PATH = COMP_DIR / "index.html"
FFMPEG = imageio_ffmpeg.get_ffmpeg_exe()

FPS = 30
DURATION = 20.0
TOTAL_FRAMES = int(FPS * DURATION)

SILENT_MP4 = WORK_DIR / "video_silent.mp4"
FINAL_MP4 = OUT_DIR / "brag.mp4"
POSTER_JPG = OUT_DIR / "brag.jpg"
POSTER_TMP_MP4 = WORK_DIR / "brag.poster.mp4"


def render_frames():
    print(f"Rendering {TOTAL_FRAMES} frames at 1920x1080 @ {FPS}fps using {FFMPEG}...")
    ffmpeg_cmd = [
        FFMPEG, "-y",
        "-f", "image2pipe",
        "-vcodec", "png",
        "-r", str(FPS),
        "-i", "-",
        "-c:v", "libx264",
        "-pix_fmt", "yuv420p",
        "-crf", "18",
        "-preset", "medium",
        str(SILENT_MP4),
    ]
    proc = subprocess.Popen(ffmpeg_cmd, stdin=subprocess.PIPE)

    with sync_playwright() as p:
        browser = p.chromium.launch(
            executable_path="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
            headless=True,
        )
        page = browser.new_page(viewport={"width": 1920, "height": 1080}, device_scale_factor=1)
        page.goto(HTML_PATH.as_uri(), wait_until="networkidle")
        page.evaluate("() => document.fonts.ready")
        page.wait_for_timeout(300)

        for i in range(TOTAL_FRAMES):
            t = i / FPS
            page.evaluate(f"window.setTime({t:.6f})")
            png_bytes = page.screenshot(type="png")
            proc.stdin.write(png_bytes)

        browser.close()

    proc.stdin.close()
    ret = proc.wait()
    if ret != 0:
        raise RuntimeError(f"FFmpeg video encode failed with code {ret}")
    print("Silent video rendered:", SILENT_MP4)


def mix_audio():
    music = COMP_DIR / "assets/music/happy-beats-business-moves-vol-12-by-ende-dot-app.mp3"
    sfx_drop = COMP_DIR / "assets/sfx/interface/drop_001.ogg"
    sfx_impact = COMP_DIR / "assets/sfx/impact/impactSoft_medium_001.ogg"
    sfx_click = COMP_DIR / "assets/sfx/ui/click2.ogg"
    sfx_bong = COMP_DIR / "assets/sfx/interface/bong_001.ogg"

    # Delays in milliseconds
    cues = [
        (sfx_drop, 2100, 0.55),    # Meet Lumi reveal
        (sfx_impact, 4150, 0.50),  # Scene 2 phone entrance
        (sfx_drop, 6650, 0.50),    # Lumi Insight card
        (sfx_click, 10400, 0.65),  # Simulated Log BBT tap
        (sfx_drop, 11200, 0.50),   # Logged pills
        (sfx_bong, 17400, 0.55),   # Final Lumi lockup
    ]

    inputs = ["-i", str(SILENT_MP4), "-i", str(music)]
    filter_parts = [
        "[1:a]atrim=0:20,asetpts=PTS-STARTPTS,volume=0.30,afade=t=in:st=0:d=0.6,afade=t=out:st=18.8:d=1.2[m]"
    ]
    mix_labels = ["[m]"]
    for idx, (path, delay_ms, vol) in enumerate(cues, start=2):
        inputs.extend(["-i", str(path)])
        lbl = f"[s{idx}]"
        filter_parts.append(f"[{idx}:a]adelay={delay_ms}|{delay_ms},volume={vol}{lbl}")
        mix_labels.append(lbl)

    filter_complex = ";".join(filter_parts) + f";{''.join(mix_labels)}amix=inputs={len(mix_labels)}:duration=first:normalize=0[aout]"

    cmd = [
        FFMPEG, "-y",
        *inputs,
        "-filter_complex", filter_complex,
        "-map", "0:v",
        "-map", "[aout]",
        "-c:v", "copy",
        "-c:a", "aac",
        "-b:a", "192k",
        "-t", str(DURATION),
        str(FINAL_MP4),
    ]
    subprocess.run(cmd, check=True)
    print("Audio mixed into:", FINAL_MP4)


def bake_poster():
    # Pick 7.8s (Scene 2 settled: Cycle Ring + Lumi Insight card + editorial copy)
    subprocess.run([
        FFMPEG, "-y", "-ss", "7.8", "-i", str(FINAL_MP4),
        "-frames:v", "1", "-q:v", "2", str(POSTER_JPG)
    ], check=True)

    # Bake poster as frame 0
    subprocess.run([
        FFMPEG, "-y", "-i", str(FINAL_MP4), "-i", str(POSTER_JPG),
        "-filter_complex", "[0:v][1:v]overlay=0:0:enable='eq(n,0)'[v]",
        "-map", "[v]", "-map", "0:a?",
        "-c:v", "libx264", "-crf", "18", "-preset", "slow", "-pix_fmt", "yuv420p",
        "-c:a", "copy", "-movflags", "+faststart",
        str(POSTER_TMP_MP4)
    ], check=True)
    os.replace(POSTER_TMP_MP4, FINAL_MP4)
    print("Poster extracted and baked as frame 0:", POSTER_JPG)


if __name__ == "__main__":
    render_frames()
    mix_audio()
    bake_poster()
    print("DONE!")
