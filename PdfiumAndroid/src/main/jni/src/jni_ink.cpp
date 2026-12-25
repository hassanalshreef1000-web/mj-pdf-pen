// Fork of MJ PDF (GPLv3). Added by MJ PDF Pen: ink that lives in the PDF.
//
// A freehand stroke becomes a real ink annotation (FPDF_ANNOT_INK): the points
// go into the annotation's ink list, the width into its border, the colour into
// its colour, and an appearance stream is written here rather than left to the
// renderer, so the line is on the page whether or not the reader's PDFium
// chooses to generate appearances for ink.
#include "jni_shared.hpp"

extern "C" { //For JNI support

static void appendNumber(std::string& stream, float value) {
    char buffer[64];
    snprintf(buffer, sizeof(buffer), "%.3f ", value);
    stream += buffer;
}

static void appendStrokeColor(std::string& stream, float red, float green, float blue) {
    appendNumber(stream, red);
    appendNumber(stream, green);
    appendNumber(stream, blue);
    stream += "RG\n";
}

static void appendInkPoint(std::string& stream, float x, float y, const char* operatorName) {
    appendNumber(stream, x);
    appendNumber(stream, y);
    stream += operatorName;
    stream += "\n";
}

static bool readPoints(JNIEnv* env, jfloatArray values, std::vector<FS_POINTF>* points) {
    if (values == NULL) {
        return false;
    }
    jsize count = env->GetArrayLength(values);
    if (count < 4 || count % 2 != 0) {
        return false;
    }
    std::vector<jfloat> raw(static_cast<size_t>(count));
    env->GetFloatArrayRegion(values, 0, count, raw.data());
    if (env->ExceptionCheck()) {
        return false;
    }
    points->clear();
    points->reserve(static_cast<size_t>(count / 2));
    for (jsize i = 0; i + 1 < count; i += 2) {
        FS_POINTF point;
        point.x = raw[static_cast<size_t>(i)];
        point.y = raw[static_cast<size_t>(i + 1)];
        points->push_back(point);
    }
    return points->size() >= 2;
}

static FS_RECTF inkBounds(const std::vector<FS_POINTF>& points, float width) {
    float left = points[0].x;
    float right = points[0].x;
    float top = points[0].y;
    float bottom = points[0].y;
    for (size_t i = 1; i < points.size(); i++) {
        left = fmin(left, points[i].x);
        right = fmax(right, points[i].x);
        top = fmax(top, points[i].y);
        bottom = fmin(bottom, points[i].y);
    }
    float half = fmax(width, 0.1f) / 2.0f;
    FS_RECTF rect;
    rect.left = left - half;
    rect.right = right + half;
    rect.top = top + half;
    rect.bottom = bottom - half;
    return rect;
}

static std::string buildInkAppearance(const FS_RECTF& rect,
                                      const std::vector<FS_POINTF>& points,
                                      float width,
                                      unsigned int red,
                                      unsigned int green,
                                      unsigned int blue) {
    std::string stream;
    stream += "q\n1 j\n1 J\n";
    appendNumber(stream, fmax(width, 0.1f));
    stream += "w\n";
    appendStrokeColor(stream, red / 255.0f, green / 255.0f, blue / 255.0f);
    appendInkPoint(stream, points[0].x, points[0].y, "m");
    for (size_t i = 1; i < points.size(); i++) {
        appendInkPoint(stream, points[i].x, points[i].y, "l");
    }
    stream += "S\nQ\n";
    return stream;
}

static bool setInkAppearance(FPDF_ANNOTATION annot,
                             const std::vector<FS_POINTF>& points,
                             float width,
                             unsigned int red,
                             unsigned int green,
                             unsigned int blue) {
    FS_RECTF rect;
    if (!FPDFAnnot_GetRect(annot, &rect)) {
        return false;
    }
    std::string appearance = buildInkAppearance(rect, points, width, red, green, blue);
    std::vector<FPDF_WCHAR> wide;
    wide.reserve(appearance.size() + 1);
    for (std::string::const_iterator it = appearance.begin(); it != appearance.end(); ++it) {
        wide.push_back(static_cast<unsigned char>(*it));
    }
    wide.push_back(0);
    return FPDFAnnot_SetAP(annot, FPDF_ANNOT_APPEARANCEMODE_NORMAL, wide.data());
}

JNI_FUNC(jboolean, PdfiumCore, nativeCreateInkAnnotation)(JNI_ARGS,
    jlong pagePtr,
    jfloatArray pointValues,
    jfloat borderWidth,
    jint red,
    jint green,
    jint blue,
    jstring groupKey
) {
    FPDF_PAGE page = reinterpret_cast<FPDF_PAGE>(pagePtr);
    std::vector<FS_POINTF> points;
    if (page == NULL || !readPoints(env, pointValues, &points)) {
        return false;
    }
    if (!FPDFAnnot_IsSupportedSubtype(FPDF_ANNOT_INK)) {
        return false;
    }
    float width = borderWidth > 0.0f ? borderWidth : 1.0f;
    FS_RECTF rect = inkBounds(points, width);

    std::string groupName = jstringToUtf8(env, groupKey);
    if (groupName.empty()) {
        groupName = makeAnnotName();
    }

    FPDF_ANNOTATION annot = FPDFPage_CreateAnnot(page, FPDF_ANNOT_INK);
    if (annot == NULL) {
        return false;
    }
    bool success = FPDFAnnot_SetRect(annot, &rect)
            && FPDFAnnot_SetColor(annot, FPDFANNOT_COLORTYPE_Color, red, green, blue, 255)
            && FPDFAnnot_SetBorder(annot, 0.0f, 0.0f, width)
            && FPDFAnnot_SetFlags(annot, FPDF_ANNOT_FLAG_PRINT)
            && FPDFAnnot_AddInkStroke(annot, points.data(), points.size()) >= 0
            && setAnnotAsciiString(annot, "NM", makeAnnotName().c_str())
            && setAnnotAsciiString(annot, "MJGroup", groupName.c_str())
            && setInkAppearance(annot, points, width, red, green, blue);
    int annotIndex = FPDFPage_GetAnnotIndex(page, annot);
    FPDFPage_CloseAnnot(annot);
    if (!success && annotIndex >= 0) {
        FPDFPage_RemoveAnnot(page, annotIndex);
    }
    return success;
}

} // extern "C"
