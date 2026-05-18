Offline dependencies for jjweb

Place these files in this folder:

1) tailwindcss.min.js
   Source URL:
   https://cdn.tailwindcss.com

2) anime.min.js
   Source URL:
   https://cdn.jsdelivr.net/npm/animejs@3.2.1/lib/anime.min.js

3) model-viewer.min.js
   Source URL:
   https://unpkg.com/@google/model-viewer/dist/model-viewer.min.js

Notes:
- File names must match exactly.
- Main page uses:
  - asset/vendor/tailwindcss.min.js
  - asset/vendor/anime.min.js
  - asset/vendor/model-viewer.min.js
- asset/index.html uses:
  - vendor/tailwindcss.min.js
  - vendor/anime.min.js
