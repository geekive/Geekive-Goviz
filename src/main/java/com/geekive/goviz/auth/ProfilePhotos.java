package com.geekive.goviz.auth;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
class ProfilePhotos {
	private final Path root;

	ProfilePhotos(@Value("${goviz.upload.root}") String directory) {
		root = Path.of(directory).toAbsolutePath().normalize().resolve("accounts/avatars");
	}

	Path path(String uid) {
		if (uid == null || !uid.matches("[A-Za-z0-9_-]{6,64}")) throw new IllegalStateException();
		return root.resolve(uid.substring(4, 6)).resolve(uid).resolve("profile.jpg");
	}

	byte[] thumbnail(MultipartFile upload) {
		if (upload.getSize() > 5L * 1024 * 1024) throw new IllegalArgumentException("사진은 5MB까지 등록할 수 있습니다.");
		try (var stream = upload.getInputStream(); var input = new MemoryCacheImageInputStream(stream)) {
			var readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) throw invalidImage();
			var reader = readers.next();
			try {
				String type = reader.getFormatName();
				if (!"JPEG".equalsIgnoreCase(type) && !"PNG".equalsIgnoreCase(type)) throw invalidImage();
				reader.setInput(input, true, true);
				int w = reader.getWidth(0), h = reader.getHeight(0);
				if (w <= 0 || h <= 0 || (long) w * h > 24_000_000L || Math.max(w,h) > 12000)
					throw new IllegalArgumentException("사진 해상도를 줄여 주세요. 최대 2,400만 화소까지 지원합니다.");
				int side = Math.min(w, h);
				var params = reader.getDefaultReadParam();
				params.setSourceRegion(new java.awt.Rectangle((w-side)/2, (h-side)/2, side, side));
				int scale = Math.max(1, side / 640);
				params.setSourceSubsampling(scale, scale, 0, 0);
				BufferedImage source = reader.read(0, params);
				var output = new BufferedImage(320, 320, BufferedImage.TYPE_INT_RGB);
				var g = output.createGraphics();
				try {
					g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
					g.drawImage(source, 0, 0, 320, 320, Color.WHITE, null);
				} finally {
					g.dispose();
				}
				var bytes = new ByteArrayOutputStream();
				ImageIO.write(output, "jpg", bytes);
				return bytes.toByteArray();
			} finally {
				reader.dispose();
			}
		} catch (IOException e) {
			throw invalidImage();
		}
	}

	private IllegalArgumentException invalidImage() {
		return new IllegalArgumentException("정상적인 JPG 또는 PNG 사진을 선택해 주세요.");
	}

	void replace(String uid, byte[] bytes) throws IOException {
		Path dest = path(uid);
		if (bytes == null) {
			Files.deleteIfExists(dest);
			return;
		}
		Files.createDirectories(dest.getParent());
		Path tmp = Files.createTempFile(dest.getParent(), "avatar-", ".tmp");
		try {
			Files.write(tmp, bytes);
			Files.move(tmp, dest, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(tmp);
		}
	}
}
