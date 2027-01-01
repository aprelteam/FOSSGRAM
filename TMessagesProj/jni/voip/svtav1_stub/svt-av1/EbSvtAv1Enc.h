#ifndef EBSVTAV1ENC_H
#define EBSVTAV1ENC_H
#include <stdint.h>
#include <stddef.h>
#ifdef __cplusplus
extern "C" {
#endif
#define EB_ErrorNone 0
typedef uint8_t EbBool;
typedef struct EbComponentType EbComponentType;

typedef enum {
    PRIVATE_DATA = 0,
    RATE_CHANGE_EVENT = 1,
    FRAME_RATE_CHANGE_EVENT = 2,
    KEY_FRAME_REQUEST_EVENT = 3,
    EOS_EVENT = 4,
    SCENE_CHANGE_EVENT = 5
} PRIV_DATA_TYPE;

typedef struct EbPrivDataNode {
    uint32_t node_type;
    void *data;
    uint32_t size;
    struct EbPrivDataNode *next;
} EbPrivDataNode;

typedef struct SvtAv1RateInfo {
    uint64_t seq_qp;
    uint64_t target_bit_rate;
} SvtAv1RateInfo;

typedef struct SvtAv1FrameRateInfo {
    uint32_t frame_rate_numerator;
    uint32_t frame_rate_denominator;
} SvtAv1FrameRateInfo;

typedef struct EbBufferHeaderType {
    uint32_t size;
    uint8_t *p_buffer;
    uint32_t n_filled_len;
    uint32_t n_alloc_len;
    uint32_t pic_type;
    uint64_t pts;
    uint32_t flags;
    uint32_t qp;
    void *metadata;
    EbPrivDataNode *p_app_private;
    void *wrapper_ptr;
    uint32_t temporal_layer_index;
} EbBufferHeaderType;
typedef struct EbSvtIOFormat {
    uint32_t width; uint32_t height;
    uint32_t y_stride; uint32_t cr_stride; uint32_t cb_stride;
    uint8_t *luma; uint8_t *cb; uint8_t *cr;
    uint32_t color_fmt; uint32_t bit_depth;
    uint32_t color_range; uint32_t color_primaries;
    uint32_t transfer_characteristics; uint32_t matrix_coefficients;
} EbSvtIOFormat;
typedef struct EbSvtAv1EncConfiguration {
    uint32_t enc_mode;
    uint32_t intra_period_length;
    uint32_t intra_refresh_type;
    int8_t hierarchical_levels;
    int8_t pred_structure;
    uint32_t source_width;
    uint32_t source_height;
    uint32_t frame_rate_numerator;
    uint32_t frame_rate_denominator;
    uint32_t encoder_bit_depth;
    uint32_t encoder_color_format;
    uint32_t profile;
    uint32_t tier;
    uint32_t level;
    uint32_t rate_control_mode;
    uint32_t target_bit_rate;
    uint32_t max_qp_allowed;
    uint32_t min_qp_allowed;
    uint32_t qp;
    uint32_t use_qp_file;
    uint32_t tile_columns;
    uint32_t tile_rows;
    uint32_t screen_content_mode;
    uint32_t enable_adaptive_quantization;
    uint32_t level_of_parallelism;
    uint32_t rtc;
    uint32_t look_ahead_distance;
    uint32_t pin_threads;
    uint32_t target_socket;
    uint8_t fast_decode;
    uint8_t film_grain_denoise_strength;
    uint32_t force_key_frames;
    uint32_t startup_mg_size;
    uint32_t logical_processors;
    uint32_t unpin_lp1;
    uint32_t unpin_target_lp1;
    uint32_t restricted_motion_vector;
    uint32_t enable_tpl_la;
    uint32_t enable_tf;
    uint32_t use_fixed_qindex_offsets;
    uint32_t max_average_brightness;
    uint32_t enable_altrefs;
    uint32_t altref_strength;
    uint32_t altref_nframes;
    uint32_t enable_overlays;
    uint32_t color_range;
} EbSvtAv1EncConfiguration;
#define EB_AV1_INVALID_PICTURE 0
#define EB_AV1_KEY_PICTURE 1
#define EB_CR_FULL_RANGE 1
#define SVT_AV1_RC_MODE_CBR 2
#define LOW_DELAY 1
#define EB_BUFFERFLAG_EOS 0x00000001
static inline int svt_av1_enc_init_handle(EbComponentType **p_handle, EbSvtAv1EncConfiguration *config_ptr) { (void)p_handle; (void)config_ptr; return 0; }
static inline int svt_av1_enc_set_parameter(EbComponentType *svt_enc_component, EbSvtAv1EncConfiguration *config_ptr) { (void)svt_enc_component; (void)config_ptr; return 0; }
static inline int svt_av1_enc_init(EbComponentType *svt_enc_component) { (void)svt_enc_component; return 0; }
static inline int svt_av1_enc_send_picture(EbComponentType *svt_enc_component, EbBufferHeaderType *p_buffer) { (void)svt_enc_component; (void)p_buffer; return 0; }
static inline int svt_av1_enc_get_packet(EbComponentType *svt_enc_component, EbBufferHeaderType **p_buffer, uint8_t pic_send_done) { (void)svt_enc_component; (void)pic_send_done; if(p_buffer) *p_buffer = 0; return 1; }
static inline int svt_av1_enc_release_out_buffer(EbBufferHeaderType **p_buffer) { (void)p_buffer; return 0; }
static inline int svt_av1_enc_stream_header(EbComponentType *svt_enc_component, EbBufferHeaderType **output_stream_ptr) { (void)svt_enc_component; if(output_stream_ptr) *output_stream_ptr = 0; return 0; }
static inline int svt_av1_enc_stream_header_release(EbBufferHeaderType *stream_header_ptr) { (void)stream_header_ptr; return 0; }
static inline void svt_av1_enc_deinit(EbComponentType *svt_enc_component) { (void)svt_enc_component; }
static inline void svt_av1_enc_deinit_handle(EbComponentType *svt_enc_component) { (void)svt_enc_component; }
#ifdef __cplusplus
}
#endif
#endif
