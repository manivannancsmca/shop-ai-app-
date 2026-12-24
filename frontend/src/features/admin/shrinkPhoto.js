const MAX_SIDE = 1200; // pixels. Enough for our pages, and customers load it fast

/**
 * Makes a photo smaller before we send it. A photo from a phone can have 10 MB.
 * The browser also turns it the right way up: phones save photos on their side and add a note about it.
 * @param {File} file
 * @returns {Promise<Blob>} a JPEG file
 */
export async function shrinkPhoto(file) {
  let photo;
  try {
    photo = await createImageBitmap(file);
  } catch {
    throw new Error("We cannot read this photo. Please choose a JPEG, PNG or WebP file.");
  }
  const scale = Math.min(1, MAX_SIDE / Math.max(photo.width, photo.height));
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.round(photo.width * scale));
  canvas.height = Math.max(1, Math.round(photo.height * scale));

  const context = canvas.getContext("2d");
  context.imageSmoothingQuality = "high";
  context.fillStyle = "white"; // JPEG has no transparent parts
  context.fillRect(0, 0, canvas.width, canvas.height);
  context.drawImage(photo, 0, 0, canvas.width, canvas.height);
  return new Promise((resolve) => canvas.toBlob(resolve, "image/jpeg", 0.9));
}
