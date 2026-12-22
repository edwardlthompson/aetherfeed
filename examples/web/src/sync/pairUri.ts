/**
 * LAN pairing utilities for AetherFeed QR code + URI-based device pairing.
 * All secrets are kept out of logs/console.
 */

/** Generate a URL-safe random passphrase using crypto.getRandomValues (zero Math.random). */
export function generatePassphrase(bytes = 18): string {
  const arr = new Uint8Array(bytes);
  crypto.getRandomValues(arr);
  const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_';
  let result = '';
  for (let i = 0; i < bytes; i++) {
    result += chars[arr[i] % chars.length];
  }
  return result;
}

/** Check if a URL is a private LAN address (loopback, localhost, *.local, RFC1918 ranges). */
export function isPrivateLanUrl(raw: string): boolean {
  try {
    const url = new URL(raw);
    if (!['http:', 'https:'].includes(url.protocol)) return false;

    const host = url.hostname.toLowerCase();

    // Loopback
    if (host === '127.0.0.1' || host === '::1' || host === 'localhost') return true;

    // .local mDNS
    if (host.endsWith('.local')) return true;

    // Parse IPv4
    const ipv4Match = host.match(/^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/);
    if (ipv4Match) {
      const [, a, b] = ipv4Match.map(Number);
      // 10.0.0.0/8
      if (a === 10) return true;
      // 192.168.0.0/16
      if (a === 192 && b === 168) return true;
      // 172.16.0.0/12 (172.16.* - 172.31.*)
      if (a === 172 && b >= 16 && b <= 31) return true;
      return false;
    }

    return false;
  } catch {
    return false;
  }
}

/** Pick the best LAN URL: prefer non-loopback private IP (10.* > 192.168.* > 172.*) , fallback to loopback. */
export function pickLanUrl(lanUrls: string[]): string {
  if (!lanUrls || lanUrls.length === 0) {
    return 'http://127.0.0.1:8797';
  }

  // Separate non-loopback and loopback URLs
  const nonLoopback = lanUrls.filter(url => {
    const host = new URL(url).hostname;
    return host !== '127.0.0.1' && host !== 'localhost' && host !== '::1';
  });

  if (nonLoopback.length === 0) {
    // Fallback to loopback
    return lanUrls.find(u => {
      const host = new URL(u).hostname;
      return host === '127.0.0.1' || host === 'localhost';
    }) ?? 'http://127.0.0.1:8797';
  }

  // Prioritize: 10.* > 192.168.* > 172.*
  const priorityOrder = (url: string): number => {
    const host = new URL(url).hostname;
    const ipv4Match = host.match(/^(\d{1,3})\.(\d{1,3})/);
    if (!ipv4Match) return 999;
    const [, a, b] = ipv4Match.map(Number);
    if (a === 10) return 1; // Highest priority
    if (a === 192 && b === 168) return 2;
    if (a === 172 && b >= 16 && b <= 31) return 3;
    return 4; // Other private ranges
  };

  nonLoopback.sort((a, b) => priorityOrder(a) - priorityOrder(b));
  return nonLoopback[0];
}

/** Build aetherfeed://pair URI (throws if URL not private LAN or passphrase blank). */
export function buildPairUri(hubUrl: string, passphrase: string): string {
  if (!passphrase || passphrase.trim().length === 0) {
    throw new Error('passphrase must not be empty');
  }
  if (!isPrivateLanUrl(hubUrl)) {
    throw new Error('hubUrl must be a private LAN address');
  }
  const encodedHub = encodeURIComponent(hubUrl);
  const encodedPass = encodeURIComponent(passphrase.trim());
  return `aetherfeed://pair?hub=${encodedHub}&pass=${encodedPass}`;
}

/** Parse aetherfeed://pair URI, validating scheme, host, private LAN hub URL, non-empty pass. */
export function parsePairUri(uri: string): { hubUrl: string; passphrase: string } | null {
  try {
    const url = new URL(uri);
    if (url.protocol !== 'aetherfeed:') return null;
    if (url.hostname !== 'pair') return null;

    const hubRaw = url.searchParams.get('hub');
    const passRaw = url.searchParams.get('pass');

    if (!hubRaw || !passRaw) return null;

    const hubUrl = decodeURIComponent(hubRaw);
    const passphrase = decodeURIComponent(passRaw);

    if (!isPrivateLanUrl(hubUrl)) return null;
    if (!passphrase || passphrase.trim().length === 0) return null;

    return { hubUrl, passphrase: passphrase.trim() };
  } catch {
    return null;
  }
}
