-- Voice notes are recorded as PCM WAV on Android.
update storage.buckets
set allowed_mime_types = array[
    'image/jpeg', 'image/png', 'image/webp', 'image/gif', 'image/heic', 'image/heif',
    'video/mp4', 'video/quicktime', 'audio/mp4', 'audio/m4a', 'audio/aac',
    'audio/mpeg', 'audio/ogg', 'audio/wav', 'audio/x-wav', 'audio/wave'
]
where id = 'media';
