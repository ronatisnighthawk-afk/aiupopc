"""离线检查：Token/图片定价不被视频解析带偏，视频/语音/Seedance 能生成可预览的表达式。不访问网络，不写库。

  python3 test_media_pricing.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import auto_pricing as ap

CFG = json.load(open(os.path.join(os.path.dirname(__file__), "pricing-config.json"), encoding="utf-8"))
FIELDS = ap.media_fields(CFG)
RATE, K = 7.0, 0.8

BAILIAN = """
<h2>华北2（北京）</h2>
<table>
<tr><th>模型</th><th>输入单价（每百万 Token）</th><th>输出单价（每百万 Token）</th></tr>
<tr><td>qwen-test</td><td>2元</td><td>8元</td></tr>
</table>
<h2>华北2（北京）</h2>
<table>
<tr><th>模型</th><th>输出单价</th></tr>
<tr><td>img-test</td><td>0.2元/张</td></tr>
</table>
<h2>华北2（北京）</h2>
<table>
<tr><th>模型 ID（Model ID）</th><th>输出视频分辨率</th><th>输出单价</th></tr>
<tr><td>wan-demo</td><td>480P</td><td>原价0.3元/秒（限时7折）</td></tr>
<tr><td>wan-demo</td><td>1080P</td><td>1.2元/秒</td></tr>
</table>
<h2>华北2（北京）</h2>
<table>
<tr><th>模型 ID（Model ID）</th><th>输出视频类型</th><th>输出视频分辨率</th><th>输出单价</th></tr>
<tr><td>wan-audio</td><td>有声视频</td><td>720P</td><td>0.6元/秒</td></tr>
<tr><td>wan-audio</td><td>有声视频</td><td>1080P</td><td>1元/秒</td></tr>
<tr><td>wan-both</td><td>无声视频audio=false</td><td>720P</td><td>0.15元/秒</td></tr>
<tr><td>wan-both</td><td>有声视频audio=true</td><td>720P</td><td>0.3元/秒</td></tr>
</table>
<h2>华北2（北京）</h2>
<table>
<tr><th>模型 ID（Model ID）</th><th>输入单价（每万字符）</th></tr>
<tr><td>cosy-demo</td><td>0.8元</td></tr>
</table>
<h2>新加坡</h2>
<table>
<tr><th>模型 ID（Model ID）</th><th>服务部署范围</th><th>输入单价（每万字符）</th></tr>
<tr><td>cosy-demo</td><td>国际</td><td>9元</td></tr>
</table>
<h2>千问3-TTS-Flash</h2>
<table>
<tr><th>模型 ID（Model ID）</th><th>输入单价（每万字符）</th><th>输出单价</th></tr>
<tr><td>qwen3-tts-demo</td><td>0.8元</td><td>不计费</td></tr>
</table>
<h2>华北2（北京）</h2>
<table>
<tr><th>模型 ID（Model ID）</th><th>输入单价</th></tr>
<tr><td>asr-demo</td><td>0.00022元/秒</td></tr>
<tr><td>asr-token</td><td>6元/百万 Token</td></tr>
</table>
"""

SEEDANCE = """
<h2>按token单价</h2>
<table>
<tr><th>模型\u200b</th><th>在线推理\u200b元/百万token\u200b</th><th>离线推理元/百万token</th></tr>
<tr><td>doubao-seedance-2.0\u200b按输出视频分辨率和输入是否包含视频区分定价</td>
    <td>输出视频分辨率为 480p，720p\u200b输入不含视频：46.00\u200b输入包含视频：28.00\u200b输出视频分辨率为 1080p\u200b输入不含视频：51.00\u200b输入包含视频：31.00</td>
    <td>7.50</td></tr>
<tr><td>doubao-seedance-1.0-pro</td><td>15.00</td><td>7.50</td></tr>
</table>
<h2>价格示例</h2>
<table>
<tr><th>分辨率</th><th>视频价格（元/s）</th></tr>
<tr><td>720p</td><td>0.99</td></tr>
</table>
"""


def usd(cny):
    return round(cny * K / RATE, 8)


def main():
    token = ap.bailian_prices(BAILIAN, CFG["bailian_region"])
    assert set(token) == {"qwen-test", "img-test"}, token.keys()
    built = ap.build(token["qwen-test"], K, RATE)
    assert built["billing_setting.billing_mode"] == "ratio"
    assert built["ModelRatio"] == round(2 * K / RATE / 2, 10)
    assert built["CompletionRatio"] == 4
    image = ap.build(token["img-test"], K, RATE)
    assert image == {"billing_setting.billing_mode": "ratio", "ModelPrice": usd(0.2)}

    video, voice = ap.bailian_media(BAILIAN, CFG["bailian_region"])
    assert "qwen-test" not in video and "img-test" not in video
    wan = ap.build_media(video["wan-demo"], K, RATE, FIELDS)
    expr = wan["billing_setting.billing_expr"]
    assert wan["billing_setting.billing_mode"] == "tiered_expr"
    assert f'u("resolution") == "480P" ? tier("480P", u("seconds") * {ap._fmt(usd(0.3))})' in expr
    assert expr.endswith(f'tier("1080P", u("seconds") * {ap._fmt(usd(1.2))})')
    assert "0.21" not in expr  # 用原价 0.3，不用页面上的限时折扣

    audio_only = ap.build_media(video["wan-audio"], K, RATE, FIELDS)["billing_setting.billing_expr"]
    assert 'u("audio")' not in audio_only
    assert 'u("resolution") == "720P"' in audio_only

    both = ap.build_media(video["wan-both"], K, RATE, FIELDS)["billing_setting.billing_expr"]
    # 只有一档分辨率：无声更便宜，写成条件；有声是最高档，不写条件，未知的 audio 按有声收
    assert both == (f'u("audio") == false ? tier("无声", u("seconds") * {ap._fmt(usd(0.15))}) : '
                    f'tier("有声", u("seconds") * {ap._fmt(usd(0.3))})')

    assert voice["cosy-demo"]["per"] == 0.8  # 不采用新加坡那一档
    chars = ap.build_media(voice["cosy-demo"], K, RATE, FIELDS)["billing_setting.billing_expr"]
    assert chars == f'tier("按字符", u("characters") * {ap._fmt(usd(0.8))} / 10000)'
    assert "qwen3-tts-demo" in voice
    assert "asr-token" not in voice and "asr-token" not in video
    seconds = ap.build_media(voice["asr-demo"], K, RATE, FIELDS)["billing_setting.billing_expr"]
    assert seconds == f'tier("按时长", u("seconds") * {ap._fmt(usd(0.00022))})'

    seed = ap.seedance_prices(SEEDANCE)
    assert set(seed) == {"doubao-seedance-2.0", "doubao-seedance-1.0-pro"}
    family = ap.build_media(seed["doubao-seedance-2.0"], K, RATE, FIELDS)["billing_setting.billing_expr"]
    assert 'u("tokens")' in family and "/ 1000000" in family
    assert 'u("has_video") == true' in family and 'u("resolution") == "1080p"' in family
    assert "0.99" not in family  # 元/秒示例表不参与
    assert ap._fmt(usd(46)) in family and ap._fmt(usd(7.5)) not in family
    flat = ap.build_media(seed["doubao-seedance-1.0-pro"], K, RATE, FIELDS)["billing_setting.billing_expr"]
    assert flat == f'tier("输出", u("tokens") * {ap._fmt(usd(15))} / 1000000)'
    expanded = ap.expand_seedance(seed, CFG)
    assert expanded["doubao-seedance-2-0-260128"] is seed["doubao-seedance-2.0"]
    assert "doubao-seedance-2.0" in expanded

    assert ap.listing_add(["qwen-test", "wan-demo"], [], {"qwen-test", "wan-demo"}, {"wan-demo"}, False) == ["qwen-test"]
    assert ap.listing_add(["wan-demo"], [], {"wan-demo"}, {"wan-demo"}, True) == ["wan-demo"]
    assert ap.listing_add(["qwen-test"], ["qwen-test"], {"qwen-test"}, set(), False) == []

    old = {"billing_setting.billing_mode": "ratio", "ModelPrice": 0.2}
    new = ap.build_media(video["wan-demo"], K, RATE, FIELDS)
    assert ap.bill_unit(old, FIELDS) != ap.bill_unit(new, FIELDS)
    assert ap.bill_unit(built, FIELDS) == "token"
    tiered = {"billing_setting.billing_mode": "tiered_expr",
              "billing_setting.billing_expr": 'tier("闲时", p * 1.5 + c * 3)'}
    assert ap.headline(tiered) == 1.5
    print("ok")


if __name__ == "__main__":
    main()
