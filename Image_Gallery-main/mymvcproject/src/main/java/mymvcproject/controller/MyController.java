package mymvcproject.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.sql.rowset.serial.SerialBlob;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.commons.CommonsMultipartFile;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

import mymvcproject.dao.imageDao;
import mymvcproject.model.Image;

@Controller
public class MyController {

    @Autowired
    private imageDao imageDao;

    @RequestMapping("/")
    public String index(Model model) {
        List<Image> allImages = imageDao.getAllImages();
        List<String> imageDataList = new ArrayList<>();
        for (Image image : allImages) {
            imageDataList.add(toBase64(image));
        }
        model.addAttribute("allImages", allImages);
        model.addAttribute("imageDataList", imageDataList);
        return "index";
    }

    @RequestMapping("/getImages")
    public ModelAndView getImages() {
        Map<String, String> imageDataMap = new LinkedHashMap<>();
        for (Image image : imageDao.getAllImages()) {
            String data = toBase64(image);
            if (!data.isEmpty()) {
                imageDataMap.put(data, image.getDescription());
            }
        }
        ModelAndView model = new ModelAndView("allimages");
        model.addObject("imageDataMap", imageDataMap);
        return model;
    }

    @RequestMapping("/addImage")
    public String addImage() {
        return "addForm";
    }

    @RequestMapping(path = "/processadd", method = RequestMethod.POST)
    public ModelAndView addImages(
            @RequestParam("image") CommonsMultipartFile[] images,
            @RequestParam("description") String description,
            @RequestParam("location") String location,
            @RequestParam("date") String date) {

        ModelAndView model = new ModelAndView("addImage");
        List<String> uploadedImages = new ArrayList<>();
        Image lastUploaded = null;

        if (description == null || description.trim().isEmpty()
                || location == null || location.trim().isEmpty()
                || date == null || date.trim().isEmpty()) {
            model.setViewName("addForm");
            model.addObject("error", "Description, location, and date are required.");
            return model;
        }

        for (CommonsMultipartFile image : images) {
            if (image == null || image.isEmpty()) {
                continue;
            }
            if (!isSupportedImageType(image.getContentType())) {
                model.setViewName("addForm");
                model.addObject("error", "Only JPEG, PNG, GIF, or WebP images are supported.");
                return model;
            }
            if (image.getSize() > 10 * 1024 * 1024) {
                model.setViewName("addForm");
                model.addObject("error", "Each image must be 10 MB or smaller.");
                return model;
            }

            try {
                Image record = new Image();
                record.setDescription(description.trim());
                record.setLocation(location.trim());
                record.setDate(date.trim());
                record.setImageType(image.getContentType());
                record.setImage(new SerialBlob(image.getBytes()));
                imageDao.insert(record);
                uploadedImages.add(toBase64(record));
                lastUploaded = record;
            } catch (Exception exception) {
                model.setViewName("addForm");
                model.addObject("error", "The image could not be saved.");
                return model;
            }
        }

        model.addObject("mulImages", uploadedImages);
        model.addObject("image", lastUploaded);
        model.addObject("row", uploadedImages.isEmpty() ? "No images uploaded" : "Inserted successfully");
        if (uploadedImages.isEmpty()) {
            model.setViewName("addForm");
            model.addObject("error", "Select at least one image file.");
        }
        return model;
    }

    @RequestMapping(path = "/processupdate", method = RequestMethod.POST)
    public RedirectView updateImage(
            @RequestParam("id") int id,
            @RequestParam("description") String description,
            @RequestParam("location") String location,
            @RequestParam("date") String date,
            @RequestParam(value = "image", required = false) CommonsMultipartFile image,
            HttpServletRequest request) {

        Image existing = imageDao.get(id);
        if (existing == null) {
            return redirect(request, "/");
        }

        existing.setDescription(description.trim());
        existing.setLocation(location.trim());
        existing.setDate(date.trim());

        if (image != null && !image.isEmpty()) {
            if (!isSupportedImageType(image.getContentType()) || image.getSize() > 10 * 1024 * 1024) {
                return redirect(request, "/update/" + id);
            }
            try {
                existing.setImage(new SerialBlob(image.getBytes()));
                existing.setImageType(image.getContentType());
            } catch (Exception exception) {
                return redirect(request, "/update/" + id);
            }
        }

        imageDao.update(existing);
        return redirect(request, "/");
    }

    @RequestMapping("/delete/{id}")
    public RedirectView delete(@PathVariable("id") int id, HttpServletRequest request) {
        imageDao.delete(id);
        return redirect(request, "/");
    }

    @RequestMapping("/update/{id}")
    public String update(@PathVariable("id") int id, Model model) {
        Image image = imageDao.get(id);
        if (image == null) {
            return "redirect:/";
        }
        model.addAttribute("image", image);
        return "update_form";
    }

    @RequestMapping("/download/{id}")
    public void downloadImage(@PathVariable("id") int id, HttpServletResponse response) throws IOException {
        Image image = imageDao.get(id);
        if (image == null || image.getImage() == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        response.setContentType(image.getImageType() == null ? "application/octet-stream" : image.getImageType());
        response.setHeader("Content-Disposition", "attachment; filename=\"image-" + id + "\"");

        try (InputStream inputStream = image.getImage().getBinaryStream();
             OutputStream outputStream = response.getOutputStream()) {
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
        } catch (SQLException exception) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    private String toBase64(Image image) {
        if (image.getImage() == null) {
            return "";
        }
        try {
            byte[] data = image.getImage().getBytes(1, (int) image.getImage().length());
            return Base64.getEncoder().encodeToString(data);
        } catch (SQLException exception) {
            return "";
        }
    }

    private boolean isSupportedImageType(String contentType) {
        return "image/jpeg".equals(contentType)
                || "image/png".equals(contentType)
                || "image/gif".equals(contentType)
                || "image/webp".equals(contentType);
    }

    private RedirectView redirect(HttpServletRequest request, String path) {
        RedirectView redirectView = new RedirectView();
        redirectView.setUrl(request.getContextPath() + path);
        return redirectView;
    }
}
