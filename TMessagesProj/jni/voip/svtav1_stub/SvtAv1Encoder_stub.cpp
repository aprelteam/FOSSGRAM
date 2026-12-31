#include "av1/SvtAv1Encoder.h"

#include <memory>
#include <vector>
#include "api/video_codecs/video_encoder.h"
#include "modules/video_coding/include/video_error_codes.h"
#include "rtc_base/logging.h"

namespace tgcalls {
namespace {

class DisabledSvtAv1Encoder final : public webrtc::VideoEncoder {
public:
    int32_t InitEncode(const webrtc::VideoCodec *, const Settings &) override {
        RTC_LOG(LS_WARNING) << "SvtAv1Encoder: disabled in this build";
        return WEBRTC_VIDEO_CODEC_ERROR;
    }
    int32_t RegisterEncodeCompleteCallback(webrtc::EncodedImageCallback *) override {
        return WEBRTC_VIDEO_CODEC_OK;
    }
    int32_t Encode(const webrtc::VideoFrame &, const std::vector<webrtc::VideoFrameType> *) override {
        return WEBRTC_VIDEO_CODEC_UNINITIALIZED;
    }
    void SetRates(const RateControlParameters &) override {}
    EncoderInfo GetEncoderInfo() const override {
        EncoderInfo info;
        info.implementation_name = "Av1Refused";
        return info;
    }
    int32_t Release() override { return WEBRTC_VIDEO_CODEC_OK; }
};

class RefusingAv1Encoder final : public webrtc::VideoEncoder {
public:
    int32_t InitEncode(const webrtc::VideoCodec *, const Settings &) override {
        RTC_LOG(LS_WARNING) << "Av1: encoding refused on this device";
        return WEBRTC_VIDEO_CODEC_ERROR;
    }
    int32_t RegisterEncodeCompleteCallback(webrtc::EncodedImageCallback *) override {
        return WEBRTC_VIDEO_CODEC_OK;
    }
    int32_t Release() override {
        return WEBRTC_VIDEO_CODEC_OK;
    }
    int32_t Encode(const webrtc::VideoFrame &, const std::vector<webrtc::VideoFrameType> *) override {
        return WEBRTC_VIDEO_CODEC_UNINITIALIZED;
    }
    void SetRates(const RateControlParameters &) override {}
    EncoderInfo GetEncoderInfo() const override {
        EncoderInfo info;
        info.implementation_name = "Av1Refused";
        return info;
    }
};

} // namespace

std::unique_ptr<webrtc::VideoEncoder> CreateSvtAv1Encoder() {
    return std::make_unique<DisabledSvtAv1Encoder>();
}

std::unique_ptr<webrtc::VideoEncoder> CreateRefusingAv1Encoder() {
    return std::make_unique<RefusingAv1Encoder>();
}

} // namespace tgcalls
