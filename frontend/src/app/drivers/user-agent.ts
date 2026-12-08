type NamedPatterns = [pattern: RegExp, name: string][];

const SYSTEMS: NamedPatterns = [
  [/Android/, 'Android'],
  [/iPhone/, 'iPhone'],
  [/iPad/, 'iPad'],
  [/Windows/, 'Windows'],
  [/Macintosh/, 'Mac'],
  [/Linux/, 'Linux'],
];

const BROWSERS: NamedPatterns = [
  [/SamsungBrowser/, 'Samsung Internet'],
  [/EdgA?\/|EdgiOS/, 'Edge'],
  [/Firefox\/|FxiOS/, 'Firefox'],
  [/Chrome\/|CriOS/, 'Chrome'],
  [/Safari\//, 'Safari'],
];

function findName(
  userAgent: string,
  namedPatterns: NamedPatterns,
): string | undefined {
  return namedPatterns.find(([pattern]) => pattern.test(userAgent))?.[1];
}

/** Describe a user agent in short form, e.g. "Android · Chrome", or "Unknown device". */
export function describeUserAgent(userAgent: string): string {
  const names = [
    findName(userAgent, SYSTEMS),
    findName(userAgent, BROWSERS),
  ].filter((name) => name !== undefined);
  return names.length > 0 ? names.join(' · ') : 'Unknown device';
}
