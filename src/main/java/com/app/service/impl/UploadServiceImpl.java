package com.app.service.impl;

import java.io.File;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.app.service.UploadService;

import jakarta.servlet.ServletContext;

@Service
public class UploadServiceImpl implements UploadService{

	@Autowired
	ServletContext app;

	@Value("${file.upload.dir}")
    private String uploadBaseDir;
	@Override
	public File save(MultipartFile file, String folder) {
		// Đường dẫn tương đối từ thư mục gốc của Assignment_Java6
		File baseDir = new File(System.getProperty("user.dir")); // Lấy thư mục hiện tại của dự án
		File dir = new File(uploadBaseDir + "/" + folder);
		
		if (!dir.exists()) {
			dir.mkdirs();
		}
		System.out.println("Thư mục lưu trữ: " + dir.getAbsolutePath());
		String s = System.currentTimeMillis() + file.getOriginalFilename();
		String name = Integer.toHexString(s.hashCode()) + s.substring(s.lastIndexOf("."));
		try {
			File savedFile = new File(dir, name);
			file.transferTo(savedFile);
			System.out.println("Tệp được lưu tại: " + savedFile.getAbsolutePath());
			return savedFile;
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}
}
