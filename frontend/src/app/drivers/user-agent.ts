type Names = [pattern: RegExp, name: string][];

const SYSTEMS: Names = [
  [/Android/, 'Android'],
  [/iPhone/, 'iPhone'],
  [/iPad/, 'iPad'],
  [/Windows/, 'Windows'],
  [/Macintosh/, 'Mac'],
  [/Linux/, 'Linux'],
];

const BROWSERS: Names = [
  [/SamsungBrowser/, 'Samsung Internet'],
  [/EdgA?\/|EdgiOS/, 'Edge'],
  [/Firefox\/|FxiOS/, 'Firefox'],
  [/Chrome\/|CriOS/, 'Chrome'],
  [/Safari\//, 'Safari'],
];

function findName(userAgent: string, names: Names): string[] {
  const found = names.find(([pattern]) => pattern.test(userAgent));
  return found ? [found[1]] : [];
}

/** Describe a user agent in short form, e.g. "Android · Chrome", or "Unknown device". */
export function describeUserAgent(userAgent: string): string {
  const parts = [
    ...findName(userAgent, SYSTEMS),
    ...findName(userAgent, BROWSERS),
  ];
  return parts.length > 0 ? parts.join(' · ') : 'Unknown device';
}
