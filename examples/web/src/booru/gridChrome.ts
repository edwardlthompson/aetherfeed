import { type BrowseNavOptions, createBrowseNav, wrapBrowse } from "../browse/browseChrome";
import { t } from "../i18n";

export type BooruPost = {
  id: string;
  remoteId: string;
  imageUrl: (size: "thumbnail" | "detail") => string;
  fileUrl: string;
  tags: string[];
};

export type BooruGridChromeOptions = {
  isEmpty?: boolean;
  onSearch?: (query: string) => void;
  onFavorite?: () => void;
  browse?: BrowseNavOptions;
  searchValue?: string;
  posts?: BooruPost[];
  onOpenGallery?: (post: BooruPost, index: number) => void;
};

export function createBooruGridChrome(root: HTMLElement, opts: BooruGridChromeOptions = {}): void {
  const isEmpty = opts.isEmpty ?? true;
  root.replaceChildren();

  const pane = document.createElement("section");
  pane.className = "af-booru-pane";
  pane.dataset.testid = "booru-pane";
  pane.setAttribute("aria-label", t("booru.title"));

  const title = document.createElement("h2");
  title.className = "af-booru-title";
  title.dataset.testid = "booru-title";
  title.textContent = t("booru.title");

  const searchLabel = document.createElement("label");
  searchLabel.className = "af-booru-search-label";
  searchLabel.dataset.testid = "booru-search-label";
  searchLabel.textContent = t("booru.search_placeholder");
  searchLabel.htmlFor = "af-booru-search";

  const search = document.createElement("input");
  search.type = "search";
  search.id = "af-booru-search";
  search.className = "af-booru-search";
  search.dataset.testid = "booru-search";
  search.placeholder = t("booru.search_placeholder");
  search.autocomplete = "off";
  search.value = opts.searchValue ?? "";
  search.addEventListener("input", () => {
    opts.onSearch?.(search.value.trim());
  });

  searchLabel.append(search);

  const favorite = document.createElement("button");
  favorite.type = "button";
  favorite.className = "af-booru-favorite";
  favorite.dataset.testid = "booru-favorite";
  favorite.setAttribute("aria-label", t("booru.favorite"));
  favorite.textContent = t("booru.favorite");
  favorite.addEventListener("click", () => {
    opts.onFavorite?.();
  });

  const main = document.createElement("div");
  main.className = "af-browse-list";
  main.append(title, searchLabel, favorite);

  if (isEmpty) {
    const empty = document.createElement("p");
    empty.className = "af-booru-empty";
    empty.dataset.testid = "booru-empty";
    empty.textContent = t("booru.empty");
    main.append(empty);
  }

  if (opts.browse) wrapBrowse(pane, createBrowseNav(opts.browse), main);
  else pane.append(main);

  // Add gallery viewer if posts are provided
  if (opts.posts && opts.posts.length > 0 && opts.onOpenGallery) {
    const gallery = document.createElement("div");
    gallery.className = "af-booru-gallery";
    gallery.dataset.testid = "booru-gallery";
    gallery.style.display = "none";
    
    const overlay = document.createElement("div");
    overlay.className = "af-booru-gallery-overlay";
    overlay.dataset.testid = "booru-gallery-overlay";
    
    const prevBtn = document.createElement("button");
    prevBtn.className = "af-booru-gallery-prev";
    prevBtn.dataset.testid = "booru-gallery-prev";
    prevBtn.setAttribute("aria-label", t("booru.prev"));
    prevBtn.textContent = "← Prev";
    
    const nextBtn = document.createElement("button");
    nextBtn.className = "af-booru-gallery-next";
    nextBtn.dataset.testid = "booru-gallery-next";
    nextBtn.setAttribute("aria-label", t("booru.next"));
    nextBtn.textContent = "Next →";
    
    const positionEl = document.createElement("div");
    positionEl.className = "af-booru-gallery-position";
    positionEl.dataset.testid = "booru-gallery-position";
    
    const closeBtn = document.createElement("button");
    closeBtn.className = "af-booru-gallery-close";
    closeBtn.dataset.testid = "booru-gallery-close";
    closeBtn.setAttribute("aria-label", t("settings.close"));
    closeBtn.textContent = "×";
    
    const imgContainer = document.createElement("div");
    imgContainer.className = "af-booru-gallery-image-container";
    imgContainer.dataset.testid = "booru-gallery-image-container";
    
    const imgEl = document.createElement("img");
    imgEl.className = "af-booru-gallery-image";
    imgEl.dataset.testid = "booru-gallery-image";
    
    imgContainer.appendChild(imgEl);
    overlay.appendChild(prevBtn);
    overlay.appendChild(nextBtn);
    overlay.appendChild(positionEl);
    overlay.appendChild(closeBtn);
    overlay.appendChild(imgContainer);
    gallery.appendChild(overlay);
    pane.appendChild(gallery);
    
    let currentIndex = 0;
    const posts = opts.posts;
    
    const updateGallery = () => {
      const currentPost = posts[currentIndex];
      imgEl.src = currentPost.imageUrl("detail");
      positionEl.textContent = `${currentIndex + 1} / ${posts.length}`;
      prevBtn.disabled = currentIndex === 0;
      nextBtn.disabled = currentIndex === posts.length - 1;
    };
    
    const openGallery = (_post: BooruPost, index: number) => {
      currentIndex = index;
      gallery.style.display = "flex";
      updateGallery();
    };
    
    const closeGallery = () => {
      gallery.style.display = "none";
      imgEl.src = "";
    };
    
    prevBtn.addEventListener("click", () => {
      if (currentIndex > 0) {
        currentIndex--;
        updateGallery();
      }
    });
    
    nextBtn.addEventListener("click", () => {
      if (currentIndex < posts.length - 1) {
        currentIndex++;
        updateGallery();
      }
    });
    
    closeBtn.addEventListener("click", closeGallery);
    
    overlay.addEventListener("keydown", (e) => {
      if (e.key === "Escape") {
        closeGallery();
      } else if (e.key === "ArrowLeft") {
        e.preventDefault();
        if (currentIndex > 0) {
          currentIndex--;
          updateGallery();
        }
      } else if (e.key === "ArrowRight") {
        e.preventDefault();
        if (currentIndex < posts.length - 1) {
          currentIndex++;
          updateGallery();
        }
      }
    });
    
    // Store openGallery on the pane for external access
    (pane as any)._openGallery = openGallery;
  }

  root.append(pane);
}
