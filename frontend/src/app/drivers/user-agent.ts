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

const DRIVER_APP = /^NewspaperRouter\//;
const DRIVER_APP_MODEL = /\(Android [^;]*; (.*)\)$/;
const UNKNOWN_MODEL = 'unknown';

function findName(
  userAgent: string,
  namedPatterns: NamedPatterns,
): string | undefined {
  return namedPatterns.find(([pattern]) => pattern.test(userAgent))?.[1];
}

function findPhoneModel(userAgent: string): string | undefined {
  const model = DRIVER_APP.test(userAgent)
    ? DRIVER_APP_MODEL.exec(userAgent)?.[1]
    : undefined;
  return model === UNKNOWN_MODEL ? undefined : model;
}

/** Describe a user agent in short form, e.g. "Android app · Pixel 9" or "Android · Chrome". */
export function describeUserAgent(userAgent: string): string {
  const names = DRIVER_APP.test(userAgent)
    ? ['Android app', findPhoneModel(userAgent)]
    : [findName(userAgent, SYSTEMS), findName(userAgent, BROWSERS)];
  const known = names.filter((name) => name !== undefined);
  return known.length > 0 ? known.join(' · ') : 'Unknown device';
}

/** Name a device in a sentence: the driver app's phone model, else its description. */
export function nameDevice(userAgent: string): string {
  return findPhoneModel(userAgent) ?? describeUserAgent(userAgent);
}
