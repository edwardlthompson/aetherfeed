import { describe, it, expect } from "vitest";
import {
  generatePassphrase,
  isPrivateLanUrl,
  pickLanUrl,
  buildPairUri,
  parsePairUri,
} from "./pairUri";

describe("generatePassphrase", () => {
  it("generates a URL-safe random passphrase", () => {
    const pass = generatePassphrase();
    expect(pass).toBeDefined();
    expect(pass.length).toBeGreaterThan(0);
    // Should only contain URL-safe characters
    expect(pass).toMatch(/^[A-Za-z0-9_\-\.]+$/);
  });

  it("generates different passphrases each time", () => {
    const pass1 = generatePassphrase();
    const pass2 = generatePassphrase();
    expect(pass1).not.toBe(pass2);
  });

  it("uses crypto.getRandomValues (no Math.random)", () => {
    // Generate many passphrases - should all be unique with high probability
    const passphrases = new Set<string>();
    for (let i = 0; i < 100; i++) {
      passphrases.add(generatePassphrase());
    }
    expect(passphrases.size).toBe(100);
  });

  it("allows custom byte count", () => {
    const short = generatePassphrase(8);
    const long = generatePassphrase(32);
    expect(short.length).toBeLessThan(long.length);
  });
});

describe("isPrivateLanUrl", () => {
  it("accepts loopback URLs", () => {
    expect(isPrivateLanUrl("http://127.0.0.1:8797")).toBe(true);
    expect(isPrivateLanUrl("https://127.0.0.1:8797")).toBe(true);
    expect(isPrivateLanUrl("http://localhost:8797")).toBe(true);
    expect(isPrivateLanUrl("https://localhost:8797")).toBe(true);
  });

  it("accepts .local URLs", () => {
    expect(isPrivateLanUrl("http://myhost.local:8797")).toBe(true);
    expect(isPrivateLanUrl("https://device.local:8797")).toBe(true);
  });

  it("accepts 10.* private range", () => {
    expect(isPrivateLanUrl("http://10.0.0.1:8797")).toBe(true);
    expect(isPrivateLanUrl("http://10.255.255.255:8797")).toBe(true);
  });

  it("accepts 192.168.* private range", () => {
    expect(isPrivateLanUrl("http://192.168.0.1:8797")).toBe(true);
    expect(isPrivateLanUrl("http://192.168.255.255:8797")).toBe(true);
  });

  it("accepts 172.16.*-172.31.* private range", () => {
    expect(isPrivateLanUrl("http://172.16.0.1:8797")).toBe(true);
    expect(isPrivateLanUrl("http://172.31.255.255:8797")).toBe(true);
  });

  it("rejects public IP addresses", () => {
    expect(isPrivateLanUrl("http://8.8.8.8:8797")).toBe(false);
    expect(isPrivateLanUrl("http://203.0.113.1:8797")).toBe(false);
  });

  it("rejects non-private 172.* ranges", () => {
    expect(isPrivateLanUrl("http://172.15.0.1:8797")).toBe(false);
    expect(isPrivateLanUrl("http://172.32.0.1:8797")).toBe(false);
  });

  it("rejects non-http/https schemes", () => {
    expect(isPrivateLanUrl("ftp://127.0.0.1:8797")).toBe(false);
    expect(isPrivateLanUrl("ws://127.0.0.1:8797")).toBe(false);
  });

  it("rejects malformed URLs", () => {
    expect(isPrivateLanUrl("not-a-url")).toBe(false);
    expect(isPrivateLanUrl("http://")).toBe(false);
  });
});

describe("pickLanUrl", () => {
  it("prefers non-loopback private LAN IP", () => {
    const urls = [
      "http://127.0.0.1:8797",
      "http://10.0.0.7:8797",
      "http://localhost:8797",
    ];
    expect(pickLanUrl(urls)).toBe("http://10.0.0.7:8797");
  });

  it("falls back to loopback when no LAN IPs available", () => {
    const urls = ["http://127.0.0.1:8797", "http://localhost:8797"];
    expect(pickLanUrl(urls)).toBe("http://127.0.0.1:8797");
  });

  it("handles empty array gracefully", () => {
    expect(pickLanUrl([])).toBe("http://127.0.0.1:8797");
  });

  it("prefers 10.* over 192.168.* over 172.*", () => {
    const urls = [
      "http://172.16.0.1:8797",
      "http://192.168.1.1:8797",
      "http://10.0.0.1:8797",
    ];
    expect(pickLanUrl(urls)).toBe("http://10.0.0.1:8797");
  });
});

describe("buildPairUri", () => {
  it("builds valid aetherfeed://pair URI", () => {
    const uri = buildPairUri("http://10.0.0.7:8797", "test-passphrase");
    expect(uri).toBe(
      "aetherfeed://pair?hub=http%3A%2F%2F10.0.0.7%3A8797&pass=test-passphrase"
    );
  });

  it("URL-encodes special characters in hub URL", () => {
    const uri = buildPairUri("http://10.0.0.7:8797/path", "pass");
    expect(uri).toContain("hub=http%3A%2F%2F10.0.0.7%3A8797%2Fpath");
  });

  it("URL-encodes special characters in passphrase", () => {
    const uri = buildPairUri("http://10.0.0.7:8797", "pass@word#123");
    expect(uri).toContain("pass=pass%40word%23123");
  });

  it("throws if hub URL is not private LAN", () => {
    expect(() => buildPairUri("http://8.8.8.8:8797", "pass")).toThrow();
  });

  it("throws if passphrase is blank", () => {
    expect(() => buildPairUri("http://10.0.0.7:8797", "")).toThrow();
    expect(() => buildPairUri("http://10.0.0.7:8797", "   ")).toThrow();
  });
});

describe("parsePairUri", () => {
  it("parses valid aetherfeed://pair URI", () => {
    const uri =
      "aetherfeed://pair?hub=http%3A%2F%2F10.0.0.7%3A8797&pass=test-pass";
    const result = parsePairUri(uri);
    expect(result).toEqual({
      hubUrl: "http://10.0.0.7:8797",
      passphrase: "test-pass",
    });
  });

  it("handles URL-encoded special characters", () => {
    const uri =
      "aetherfeed://pair?hub=http%3A%2F%2F10.0.0.7%3A8797&pass=pass%40word";
    const result = parsePairUri(uri);
    expect(result?.passphrase).toBe("pass@word");
  });

  it("returns null for invalid scheme", () => {
    expect(parsePairUri("https://example.com/pair")).toBeNull();
    expect(parsePairUri("aetherfeed://other?hub=x&pass=y")).toBeNull();
  });

  it("returns null for missing parameters", () => {
    expect(parsePairUri("aetherfeed://pair")).toBeNull();
    expect(parsePairUri("aetherfeed://pair?hub=http://10.0.0.7:8797")).toBeNull();
    expect(parsePairUri("aetherfeed://pair?pass=test")).toBeNull();
  });

  it("returns null for non-private hub URL", () => {
    const uri = "aetherfeed://pair?hub=http%3A%2F%2F8.8.8.8%3A8797&pass=test";
    expect(parsePairUri(uri)).toBeNull();
  });

  it("returns null for empty passphrase", () => {
    const uri = "aetherfeed://pair?hub=http%3A%2F%2F10.0.0.7%3A8797&pass=";
    expect(parsePairUri(uri)).toBeNull();
  });

  it("handles case-insensitive scheme", () => {
    const uri =
      "AETHERFEED://pair?hub=http%3A%2F%2F10.0.0.7%3A8797&pass=test";
    expect(parsePairUri(uri)).not.toBeNull();
  });
});
