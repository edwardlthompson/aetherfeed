import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import en from "../locales/en.json";
import { createBooruGridChrome } from "./gridChrome";

const messages = en as Record<string, string>;

describe("createBooruGridChrome", () => {
  let root: HTMLElement;

  beforeEach(() => {
    root = document.createElement("div");
    document.body.append(root);
  });

  afterEach(() => {
    root.remove();
  });

  it("renders title, search field, favorite affordance, and empty state", () => {
    createBooruGridChrome(root);

    const pane = root.querySelector<HTMLElement>("[data-testid='booru-pane']");
    expect(pane).not.toBeNull();
    expect(pane?.getAttribute("aria-label")).toBe(messages["booru.title"]);

    expect(root.querySelector("[data-testid='booru-title']")?.textContent).toBe(
      messages["booru.title"],
    );

    const search = root.querySelector<HTMLInputElement>("[data-testid='booru-search']");
    expect(search).not.toBeNull();
    expect(search?.placeholder).toBe(messages["booru.search_placeholder"]);
    expect(search?.type).toBe("search");

    const favorite = root.querySelector<HTMLButtonElement>("[data-testid='booru-favorite']");
    expect(favorite?.textContent).toBe(messages["booru.favorite"]);
    expect(favorite?.getAttribute("aria-label")).toBe(messages["booru.favorite"]);

    expect(root.querySelector("[data-testid='booru-empty']")?.textContent).toBe(
      messages["booru.empty"],
    );
  });

  it("hides empty state when isEmpty is false", () => {
    createBooruGridChrome(root, { isEmpty: false });
    expect(root.querySelector("[data-testid='booru-empty']")).toBeNull();
  });

  it("invokes search and favorite callbacks", () => {
    const onSearch = vi.fn();
    const onFavorite = vi.fn();
    createBooruGridChrome(root, { onSearch, onFavorite });

    const search = root.querySelector<HTMLInputElement>("[data-testid='booru-search']");
    search!.value = " landscape";
    search!.dispatchEvent(new Event("input"));
    expect(onSearch).toHaveBeenCalledWith("landscape");

    root.querySelector<HTMLButtonElement>("[data-testid='booru-favorite']")!.click();
    expect(onFavorite).toHaveBeenCalledOnce();
  });

  it("replaces prior content when re-rendered", () => {
    createBooruGridChrome(root, { isEmpty: true });
    createBooruGridChrome(root, { isEmpty: false });
    expect(root.querySelectorAll("[data-testid='booru-pane']")).toHaveLength(1);
    expect(root.querySelector("[data-testid='booru-empty']")).toBeNull();
  });

  it("renders gallery viewer when posts and onOpenGallery are provided", () => {
    const posts = [
      { id: "1", remoteId: "r1", imageUrl: () => "img1.jpg", fileUrl: "f1.jpg", tags: ["tag1"] },
      { id: "2", remoteId: "r2", imageUrl: () => "img2.jpg", fileUrl: "f2.jpg", tags: ["tag2"] },
    ];
    const onOpenGallery = vi.fn();
    createBooruGridChrome(root, { posts, onOpenGallery });

    const gallery = root.querySelector("[data-testid='booru-gallery']");
    expect(gallery).not.toBeNull();
    expect((gallery as HTMLElement).style.display).toBe("none");
  });

  it("opens gallery and shows first image when onOpenGallery is called", () => {
    const posts = [
      { id: "1", remoteId: "r1", imageUrl: (s: string) => `img1-${s}.jpg`, fileUrl: "f1.jpg", tags: ["tag1"] },
      { id: "2", remoteId: "r2", imageUrl: (s: string) => `img2-${s}.jpg`, fileUrl: "f2.jpg", tags: ["tag2"] },
    ];
    const onOpenGallery = vi.fn();
    createBooruGridChrome(root, { posts, onOpenGallery });

    const pane = root.querySelector<HTMLElement>("[data-testid='booru-pane']");
    (pane as any)?._openGallery(posts[0], 0);

    const gallery = root.querySelector<HTMLElement>("[data-testid='booru-gallery']");
    expect(gallery?.style.display).toBe("flex");

    const img = root.querySelector<HTMLImageElement>("[data-testid='booru-gallery-image']");
    expect(img?.src).toContain("img1-detail.jpg");

    const position = root.querySelector("[data-testid='booru-gallery-position']");
    expect(position?.textContent).toBe("1 / 2");
  });

  it("disables Prev button at start and Next button at end", () => {
    const posts = [
      { id: "1", remoteId: "r1", imageUrl: (s: string) => `img1-${s}.jpg`, fileUrl: "f1.jpg", tags: ["tag1"] },
      { id: "2", remoteId: "r2", imageUrl: (s: string) => `img2-${s}.jpg`, fileUrl: "f2.jpg", tags: ["tag2"] },
    ];
    const onOpenGallery = vi.fn();
    createBooruGridChrome(root, { posts, onOpenGallery });

    const pane = root.querySelector<HTMLElement>("[data-testid='booru-pane']");
    
    // Open first image - Prev should be disabled
    (pane as any)?._openGallery(posts[0], 0);
    const prevBtn = root.querySelector<HTMLButtonElement>("[data-testid='booru-gallery-prev']");
    const nextBtn = root.querySelector<HTMLButtonElement>("[data-testid='booru-gallery-next']");
    expect(prevBtn?.disabled).toBe(true);
    expect(nextBtn?.disabled).toBe(false);

    // Open last image - Next should be disabled
    (pane as any)?._openGallery(posts[1], 1);
    expect(prevBtn?.disabled).toBe(false);
    expect(nextBtn?.disabled).toBe(true);
  });

  it("navigates with Prev and Next buttons", () => {
    const posts = [
      { id: "1", remoteId: "r1", imageUrl: (s: string) => `img1-${s}.jpg`, fileUrl: "f1.jpg", tags: ["tag1"] },
      { id: "2", remoteId: "r2", imageUrl: (s: string) => `img2-${s}.jpg`, fileUrl: "f2.jpg", tags: ["tag2"] },
      { id: "3", remoteId: "r3", imageUrl: (s: string) => `img3-${s}.jpg`, fileUrl: "f3.jpg", tags: ["tag3"] },
    ];
    const onOpenGallery = vi.fn();
    createBooruGridChrome(root, { posts, onOpenGallery });

    const pane = root.querySelector<HTMLElement>("[data-testid='booru-pane']");
    (pane as any)?._openGallery(posts[0], 0);

    let img = root.querySelector<HTMLImageElement>("[data-testid='booru-gallery-image']");
    expect(img?.src).toContain("img1-detail.jpg");

    // Click Next to go to second image
    root.querySelector<HTMLButtonElement>("[data-testid='booru-gallery-next']")!.click();
    img = root.querySelector<HTMLImageElement>("[data-testid='booru-gallery-image']");
    expect(img?.src).toContain("img2-detail.jpg");

    // Click Prev to go back to first image
    root.querySelector<HTMLButtonElement>("[data-testid='booru-gallery-prev']")!.click();
    img = root.querySelector<HTMLImageElement>("[data-testid='booru-gallery-image']");
    expect(img?.src).toContain("img1-detail.jpg");
  });

  it("navigates with ArrowLeft and ArrowRight keys", () => {
    const posts = [
      { id: "1", remoteId: "r1", imageUrl: (s: string) => `img1-${s}.jpg`, fileUrl: "f1.jpg", tags: ["tag1"] },
      { id: "2", remoteId: "r2", imageUrl: (s: string) => `img2-${s}.jpg`, fileUrl: "f2.jpg", tags: ["tag2"] },
    ];
    const onOpenGallery = vi.fn();
    createBooruGridChrome(root, { posts, onOpenGallery });

    const pane = root.querySelector<HTMLElement>("[data-testid='booru-pane']");
    (pane as any)?._openGallery(posts[0], 0);

    let img = root.querySelector<HTMLImageElement>("[data-testid='booru-gallery-image']");
    expect(img?.src).toContain("img1-detail.jpg");

    // Press ArrowRight to go next
    const overlay = root.querySelector<HTMLElement>("[data-testid='booru-gallery-overlay']");
    const rightKey = new KeyboardEvent("keydown", { key: "ArrowRight" });
    overlay?.dispatchEvent(rightKey);
    img = root.querySelector<HTMLImageElement>("[data-testid='booru-gallery-image']");
    expect(img?.src).toContain("img2-detail.jpg");

    // Press ArrowLeft to go prev
    const leftKey = new KeyboardEvent("keydown", { key: "ArrowLeft" });
    overlay?.dispatchEvent(leftKey);
    img = root.querySelector<HTMLImageElement>("[data-testid='booru-gallery-image']");
    expect(img?.src).toContain("img1-detail.jpg");
  });

  it("closes gallery with Escape key", () => {
    const posts = [
      { id: "1", remoteId: "r1", imageUrl: (s: string) => `img1-${s}.jpg`, fileUrl: "f1.jpg", tags: ["tag1"] },
    ];
    const onOpenGallery = vi.fn();
    createBooruGridChrome(root, { posts, onOpenGallery });

    const pane = root.querySelector<HTMLElement>("[data-testid='booru-pane']");
    (pane as any)?._openGallery(posts[0], 0);

    let gallery = root.querySelector<HTMLElement>("[data-testid='booru-gallery']");
    expect(gallery?.style.display).toBe("flex");

    // Press Escape to close
    const overlay = root.querySelector<HTMLElement>("[data-testid='booru-gallery-overlay']");
    const escapeKey = new KeyboardEvent("keydown", { key: "Escape" });
    overlay?.dispatchEvent(escapeKey);

    gallery = root.querySelector<HTMLElement>("[data-testid='booru-gallery']");
    expect(gallery?.style.display).toBe("none");
  });

  it("closes gallery with Close button", () => {
    const posts = [
      { id: "1", remoteId: "r1", imageUrl: (s: string) => `img1-${s}.jpg`, fileUrl: "f1.jpg", tags: ["tag1"] },
    ];
    const onOpenGallery = vi.fn();
    createBooruGridChrome(root, { posts, onOpenGallery });

    const pane = root.querySelector<HTMLElement>("[data-testid='booru-pane']");
    (pane as any)?._openGallery(posts[0], 0);

    let gallery = root.querySelector<HTMLElement>("[data-testid='booru-gallery']");
    expect(gallery?.style.display).toBe("flex");

    // Click Close button
    root.querySelector<HTMLButtonElement>("[data-testid='booru-gallery-close']")!.click();

    gallery = root.querySelector<HTMLElement>("[data-testid='booru-gallery']");
    expect(gallery?.style.display).toBe("none");
  });
});
