import { encode } from 'uqr';

export interface QrCode {
  viewBox: string;
  path: string;
}

/** Draw `text` as a QR code: an SVG view box and one path of dark modules, with a quiet zone. */
export function drawQrCode(text: string): QrCode {
  const { size, data } = encode(text, { border: 4 });
  const path = data
    .flatMap((row, y) =>
      row.flatMap((isDark, x) =>
        isDark ? [`M${String(x)} ${String(y)}h1v1h-1z`] : [],
      ),
    )
    .join('');
  return { viewBox: `0 0 ${String(size)} ${String(size)}`, path };
}
