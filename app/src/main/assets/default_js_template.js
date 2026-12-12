// 类名（需要加 .）|| id（需要加 #）|| 标签名
var selector = '%selector%';
var enterFullscreenButton = '%enter_fullscreen_button%';
var playingCheckEnabled = %playing_check_enabled%;
var qualitySelector = '%quality_selector%';
var highestQualitySelector = '%highest_quality_selector%';
var qualityLevel = %quality_level%;

function wvt_isValidSelector(value) {
    return typeof value === 'string' && value.length > 0 && value.indexOf('%') !== 0 && value !== 'null';
}

// Picks a quality menu item (0 = highest, 1 = middle, 2 = lowest) once per page.
function wvt_applyQuality() {
    if (window.wvt_qualityApplied || !wvt_isValidSelector(qualitySelector)) { return; }
    // Switching before playback starts can stop the player from starting at all (seen on tv.cctv.com).
    var video = window.wvt_video;
    if (!video || video.tagName !== 'VIDEO' || video.paused || video.currentTime <= 0) { return; }
    var items = document.querySelectorAll(qualitySelector);
    if (items.length === 0) { return; }
    var item;
    if (qualityLevel === 0 && wvt_isValidSelector(highestQualitySelector)) {
        item = document.querySelector(highestQualitySelector);
    } else {
        var i = qualityLevel === 0 ? 0 : (qualityLevel === 2 ? items.length - 1 : Math.floor((items.length - 1) / 2));
        item = items[i];
    }
    window.wvt_qualityApplied = true;
    if (!item) {
        console.log("Highest quality item not offered, keep player default.");
        return;
    }
    if (item.classList.contains('active')) {
        console.log("Quality [" + item.innerText.trim() + "] already selected.");
        return;
    }
    console.log("Select quality [" + item.innerText.trim() + "].");
    item.click();
}

function wvt_onTimeUpdate(video) {
    var now = Date.now();
    if (now - window.wvt_lastNotifyVideoPlaying >= 1000) {
        video.muted = false;
        video.volume = 1;
        if (playingCheckEnabled) {
            window.main.notifyVideoPlaying();
            window.wvt_lastNotifyVideoPlaying = now;
        }
    }
}

function wvt_reportVideoSize(video) {
    window.main.setVideoSize(video.videoWidth, video.videoHeight);
}

function wvt_setupVideo(video) {
    if (video.wvt_setup) { return; }
    if (document.fullscreenElement) { document.exitFullscreen(); }
    if (playingCheckEnabled) { window.main.enablePlayCheck(); }
    window.wvt_lastNotifyVideoPlaying = 0;
    video.autoplay = true;
    video.defaultMuted = false;
    video.style['object-fit'] = 'fill';
    if (!video.paused) {
        console.log("Video is playing, enter fullscreen now.");
        window.main.schemeEnterFullscreen();
        wvt_reportVideoSize(video);
    }
    video.addEventListener('play', function() {
        console.log("Video state: PLAY.");
        window.main.schemeEnterFullscreen();
        if (playingCheckEnabled) {
            window.main.notifyVideoPlaying();
            window.wvt_lastNotifyVideoPlaying = Date.now();
        }
    });
    video.addEventListener('pause', function() { console.log("Video state: PAUSE."); });
    video.addEventListener('timeupdate', function() { wvt_onTimeUpdate(video); });
    video.addEventListener('error', function() { console.log("Video state: ERROR."); });
    video.addEventListener('canplay', function() {
        console.log("Video state: CANPLAY.");
        wvt_reportVideoSize(video);
    });
    video.wvt_setup = true;
}

function wvt_setupNonVideo() {
    window.main.schemeEnterFullscreen();
}

function wvt_loop(counter) {
    if (window.wvt_video) {
        if (!document.documentElement.contains(window.wvt_video)) {
            console.warn("Loop " + counter + ", wvt_video is not on the document, set it to null.");
            window.main.disablePlayCheck();
            if (document.fullscreenElement) { document.exitFullscreen(); }
            window.wvt_video = null;
        } else {
            wvt_applyQuality();
        }
    } else {
        var element = document.querySelector(selector);
        if (element) {
            console.log("Loop " + counter + ", element [" + selector + "] found, tag name is " + element.tagName + ".");
            window.wvt_video = element;
            if (element.tagName === 'VIDEO') {
                wvt_setupVideo(element);
            } else {
                wvt_setupNonVideo();
            }
        } else if (counter % 10 === 0) {
            console.error("Loop " + counter + ", element [" + selector + "] not found.");
        }
    }
    var interval = document.fullscreenElement ? 5000 : (window.wvt_video ? 1000 : 300);
    setTimeout(function() { wvt_loop(counter + 1); }, interval);
}

function wvt_fullscreenVideo() {
    if (document.fullscreenElement === null) {
        if (window.wvt_video && document.documentElement.contains(window.wvt_video)) {
            var element = wvt_isValidSelector(enterFullscreenButton)
                ? document.querySelector(enterFullscreenButton)
                : null;
            if (element !== null) {
                element.click();
            } else {
                window.wvt_video.requestFullscreen();
            }
        } else {
            console.error("wvt_video is null.");
        }
    } else {
        console.error("already in fullscreen.");
    }
}

function wvt_main() {
    if (!wvt_isValidSelector(selector)) {
        console.error("selector [" + selector + "] is invalid.");
        return;
    }
    document.onkeydown = function(e) {
        console.log('Key down: ' + e.key);
        if (e.key === 'f') { wvt_fullscreenVideo(); }
    };
    setTimeout(function() { wvt_loop(0); }, 100);
}

if (!window.wvt_javascriptInjected) {
    console.log("WebViewTv javascript injected successfully.");
    console.log("selector=[" + selector + "], enterFullscreenButton=[" + enterFullscreenButton
        + "], playingCheckEnabled=[" + playingCheckEnabled + "].");
    window.wvt_javascriptInjected = true;
    wvt_main();
} else {
    console.error("WebViewTv javascript already injected.");
}