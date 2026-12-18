# assets

Every image, icon or font imported from React code lives here; files that need a fixed URL (favicon, robots.txt) go in `public/`.

| Asset                        | Folder     |
| ---------------------------- | ---------- |
| Logo                         | `logo.svg` |
| Images                       | `images/`  |
| Icons not in `lucide-react`  | `icons/`   |
| Self-hosted fonts (`.woff2`) | `fonts/`   |

- Render images through `components/common/Image` (fixed size, lazy by default; `priority` only for the logo or hero).
- Check `lucide-react` before adding an icon.
- No personal data, raw camera output or test fixtures here; compress images before committing.
