package com.mycalc.app

import androidx.compose.ui.draw.drawBehind
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.launch
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BG_C: Color get() = Theme.p.bg
private val KEY_C: Color get() = Theme.p.key
private val LINE_C: Color get() = Theme.p.line
private val DIM_C: Color get() = Theme.p.dim
private val ACC_C: Color get() = Theme.acc

private const val ICON = "UklGRiQXAABXRUJQVlA4WAoAAAAQAAAA/wAA/wAAQUxQSBUHAAAB8IZtmyFJ27btEZGoxmnb/mXbts3Ltq9rbPvfads2xrp8XWO2rhpPZ0ZmxL4s09mq7qWOyx0RkNhIUiRFdh113zLDXcUXlYoK4yhQALDXWff98pGPvlywgZ5VI54bFnz50eM/u/rkfQqHURDFgUJvigqiEADiY6785vDH3/xs7qK1TWXLqhJbblq7eM77rz0x7JtXHhMD0FEU9pYfKBPotrlDzry9/7MLN7PqZfPCZ/tde/oBAGACo3pDKQUE9QfcPnlOK0nmmbU2y3NXbXB5uwOEJP8xfeRFe9WZwoHW4+i2zYnOHztjXeJJeu/b1rFKxft2Bwzd1pZPB5+mgTDSPbsiLGngoK88NLtcXJ/lzrPKxbs8K54nmj+fev+BgOnJi2AdADj89qmL2+aSxDpWzeRZmmQk/zb11oMABLqnCtDbnf7wZjK3NmfVTZ6mOblu0on1CuiZEcTAidOWpMXzcjWO996RrUtGHQXEQeUxMbDn9z7aROZZ7lml4/PMkeV3v7cnEOtK39BSKJ09poFMk042pypvDNkw5uy47aCsZGmF+ltmka2pZ9WPtwk565b6tgOzkvcxsPu41Z7eCVAsHHh+zdidUQorNUwEnPXCetI6ChFnyXWPnApEpjJlsP3lb5CJpSBJE/LlS0swpiKzqH/gL0xSR1HiUsv5t9aiApOqpOq+uobOeQoTnzuu/kqdKnV3mAD131xEl4pTpE89F32zHoHpXmls940/06YUKdsm//yN7bv3CypC3VeWc6ujUHFbufwrtYhUN8rU37uGVqwineXqm2PT5aF0jMv/SpdSsKSO8y9CrLs4jMJpbzITrUib8Y3ToUxXN2G3l5g6LxvepXxpN+gujRJK4zbRClekt9w0roRSl55a2O62tUwcxYtLuPa27aJAdUqMU6czsyxEvDXTT0WsOt+EnUbRi1ik9Ry1U2cboELgB2W6XEZyx/IP0MldsMAEJ3/WwSIR13x2cmCCjohRO3W9TSlmUrt+ai3ijuZDc+pyJhQ0CZefasL20yrSRz6aMZWUlNmjR+qoOK1UgJvWM3eS4nKuvwmBKgyj9L7T6DOKmsxz2r66uA0B8LUlzueyknu35GuFtVAa+mFvvZcV761/WEMrIFDhWXOYClukTznn7FAFQIy6CWVn5cW68oTCbY8QB81nllPc5Bln74MQoYpvXseEAidhy1VGBSUcOCmRmmTCASjFOHtB7q3EWO/+cA5KAe5M6ZzEOMf0DgSo6U9mFDkZ2b8GOPo5yXnuaKir/0jmMpOTf7xa4Vsb6Z3MOM+N3wKGM/deZrzPORy7PERLsWP50C5nvCY7r53xwOe0Xmq85ecP/Hqu7Mz99SOLmFHsZFz0yIcNzOUmZ8OH05tlp3n6wjKd3DiWF26w9HLjaTdQ/Ph/8Yvs858+/+nznz7/6fOfPv/p858+//nfAf7933eJ+H3XrJe9756c5QXS913UMvOjtbKz8rXHFsved9VfJv10jux9d83+6fUfys4HN5z0suh9t/nXTt79YcnJ+NAesvfd53x/CN93YfkrUFf9QfK+G/9wtcJRovdd+cIxQE0/yelXQogb1tPlQvdduv5GhCWcNkvovltTn310Akox9hkmdN+1rWz97e6IjcYFzWyVmZaLoA1C7PMFMyfwTMYv9kUIxKgd3Owk7jvaNQ+uQQwEypz8BRN5SfjFyUYFgDIw01wmb9/dWT7FwCgAAfDA38Ttuzzzbt6tQAAAWul9plHamx6WnLyHVrq9dcJNLT4T9VOeu9U3IFQd9N1/yBQrrXdAMmxf3YF/iw71sStkve3VyhXHqlB36N0Qj2yygk5b2zSyBnHH3hXm6A9k9a744GjTsXeFCoAfyurd8UOgE/MUrbCzqN4lY3aG0p0qJwnq3ZLz/RMRqS551zSIuCZPuOyqmihQYnv3pGwZGKtSlzQLNXZ+chtePN8IPr49tO6qd9OJr4u3xuZ8/SQo01XvqhIunC+fd9X08xBr1XXvrvjm1dJ5d628RJmwO+JhqJXPu6wGkeqmc5983m2BqYR3nZfJu44F7zqtK+Dd95XVInn3OedXVsK7D1Aham+dz1Qe78KUMy4vIVCV8W6sufh1cbwbU/LlixSMqZh35ZnyeFc2PHIqVGTE9u50S/rthDhUcnuXfnhlHZRWInu3JgnZMOa0ACpQgnvX7gHEWmLvXnpya8G7NzIyexc7snHw8fUKUL3Cuzm1rprOJYWLy7njb94HQKAF9a72HXpXfzn55r2L3tW9wLv7grFfllurn3e3934bhQMl29Ly6eBTDRCGurd4l+9z7fi5Vc67vHB42KxwcJTf73/xXnUaUEr1Hu92c1C19G5fv+DZfteeuHd773ZBveubV/5lzvuvPdLvaxX3rpfDu3/6q1N+cd0pexdPJnEFL2wBAFZQOCDoDwAAkF4AnQEqAAEAAT4pFIhDIaEhEVsNXBgChLOh2+gG8dkyAwsFoAwX+V44qsQH4AcH9a5+HPe8kT5TESvx77RPnZ6d/EA/gH4Afv/xAP4B/gP8B/APe36QD9AOsz/gHqAfsr6a367/BP+0v7MfAN+uWlRfB//t/XvAn9h/yA9pfwz+D/Dflv+0Ha0iWdcf3T8u/yA6T+AF+LfyT+2fbH790JXeFQB+G/zn/I/3H9yvOU1RMgD+L/2L/QfmlzMPmPsD/k7/bflp/VfpN/fv/D/hfzA9wH5Z/iv+J/ivgQ/lv9C/z39x/yH/W/v3//8Un7G+xX+rZA68HHlW6VByO3fkpMb6IY6RsBcqaWJuJIjiHn7z+LzsNQU0Rm+XGf70f3cC0KkjaHnZRkFuE1Fv0HYzNoVIlw/mIDsKI6GzRPVp5a9wFso+txNC2XxI0MJdCUV0cn//7D8+TpPcFA9UTJ1OcWowxecKE5D7bv5Uf293okHGMTCw4OKSG0aiLB8O7yRbgoH5cr4XciVnNwhOF5+L1vRCoK7mzZSgO0umRqWFNFvBX9OtZnSLPABF9VEnDiHs23I0QaqLSgG/G7NczbaMHGY58piVUL3Q/Zp+tTXXCmvrsRxELyhlPF9AmNxT4677KVn7WEduIwF09Kynjy6w5rUi3DTM1HRxQoFbzXM2TV200CuMj0QW9isCujIFbr05vPxIxvQcgsRLSDjZRWvoozE+8lLLKJZ4OuXXQpCvNffmHyRHgRAue9QwGLxomN6e9kxPd7rb6tzX82MKL/02XX8F1OaRJBYLanSrMPY3BR/Bv4dGb7+SRzHSutttP4QFytxDgcvgPliWb/d4K/C3UUbyu8baYCLIhIy7KrfJx0hqVNafrhBgIIEAOcU7O7Jfd1piI8x6/h6n1fU1W3zmeFEr15KMK5ARtkpvVNbw9wYOQQxTcqFLW2LHbXqNOC9LveZnFcW0fWMfjkZJy8rkUfY7tqdTkn727e6wgFcN6+bgr+GYV633zuel5XegAP7/DWU0H5lEkN53j0YztxVbjsKzHOOVRhxZ+cXarar+hL3sguE/BP//Kr/9wwpAPFcrGsVCp4+d+y0dCoPtjHohZV2SFyasIFx/io9PV1fV+LbjEEG/ymnt7tzWx2y5NYPnmArpRy6tYj80KUnx1dYz4dGQndm6WWjI0fOlOQbbbktKn3xWdO8i0nJUv1hbv1XA5ajlPqW7CHSTO3YFyjDxHwL7dDQ8guRSR3/qs/cfPVU5zn0R15EQgWS6rcwW9tSKvQBTmCtWuljEjXNe6YkwDWFbadpgLW1Jncf3DTFTTjJngWDtMpV71GWmCbfC3PgaMrLnqj5TFOIBHI9p3g0Nz0Lf/PLd7XaKpM+t3275+LkYxwaYVKHITS7LWmVQ3rfJMNI0vwMmYVFTgUJ383lT8Rkvi9RClfOXP1XE8Bb+bOP27UG1DXdmwBVMo0dxCNns6vHTSPeEqU9hpNZM8r8N815uuBYZ8rUNRK46v713IP8LYzACcMAwKVuuNtdS//kR+RoskcXTSlaz8TcOc+U4xZP9feBke+fMLgf6PqWxoHpjEDhDYdmatcG6peIqTx/7e4GZ3xbag7r/jo6mYL05ndiVycJGgn4YA14ibB60QLd6A2UwH/BI4mGjXt4+qJxJ/UbCqG+z6ur4fiO6ve81tvPiL4WmbK/wsAAoo6ACEfmAo28fb/ydgAJLpNde98LkzoBlhTCfkHACh6dJpEAb5sJmVjOv3kHvhvmnMmNt3hc3/6xkX/lVrzk+vUDpwYHYJ+Nw9R3bHcACNDYTZRXgRDuouN0VezS1I/8FDZr6uOVyEMnhkEGn5fo27Afdv//2mfei5//8ccRO8pccANwkIijZz1KAusgHyGqhUxpZX8wNmfdJVcYDGLG7ker/85gROkioMxxxIL/6pWppEfE8+wlpsXLZuBwEooQTn74j2MBhRX+Uk07Z8uLZxaxqjsPGB6yus6dPKQWMQW1Md33RvcdOgb4V10c91UIwfIFci/SteFIsGdDasiYx7MsLTuq3hIUHrxDXucUiLfRAXPlAJpnytTSf6BBrKgL43i/PusMpWfDHzyd1y6P/tAm+lR92p1XK5u5ZSgd/7s4r8Sb26h3+ScRiKVYm2WwfMO5mH6fh0o7+jmfrty7AUlpgOxzshrT/0aAuoDkUTb1DkLFffInKZ3/HYGB5O0H9RlNWIcThrG8SLOY2aWU3XfYBZOkuyW1OCnpQ9Gd7cSZDFJp94CE5Ce0UIyzi0WxAkHEdHOhAo/WD/P8UZ4CiTIGTflrE61AwGz+8JIBQ2HEHd2CwAModY8MF+/WxRPqtpy+5ylarekB1TAUeP/VK/+Ypn2V7Q5QbtTNfVgbCpMx9ICxpXD02R2b7eyaJqhRSuvEd5KABVilTEo7f6zMMY41dB2TMXAc6yPpf5tE5dFm6bb0yLjtpYFCvm9ALR60gxVZBbJnwfR0eSNJoPATjd2Psp8Z4iLb8yYuXFGs1T02Wsgn6rLd/UFOSO+zZiQZQuIHJ67IlXl0+PHlG24yAfvzRklwXoxffSy6Yet4vJLd1z2YgSWIcxwbz3Lo/qVGHgnJUfKK6YW2sd6c4J7aoFMKX8uACiAgHpgFs9xJY3QwSJjH0tYdtIWuakMNF/YafOYZiwQa93hJc1KYfbR+irjDuea/1D7oTh50Add3hHYpY5152G6uzNcqmhtgtyt++A0qGBSagSDOTCvOYH2XboLvSgEcwUkTu3AP4KpLBQ51zXWq+3VXVKoNZ9ANV9XkdGDeywaPYPA+hWHjn3Y05pB2TR/x4PdkoE5V2stLO35bGLAnrd3vMA/tnQLoF/aJ9gZ5urPt/gc/DNExj/fsfrEQWPmpaaZtHCiyBYjpA3cwPzudPBHExThxRf/xOM3+ZXHgup9tCPETRGRsaI2L/PPHCAW0SgOmEYqkQOCrmFTB06Tma7BlhjgnbfCZ1Ko/0nJ7f2K7WeXYNLN5dGHge8YX9TYIcaujnT9fnkDdULoRnYSurDvhMqNZwq2SS5N//DGK3un3BwNNcnMtAFK8Rw4H92SXY671+sS/JQan6x8XR0Yx663oDfsUSys6pN4l4HfxY5e5DfHQqGvtuTpGnQsWW4xS8nCtPOihIr/+U3xkq0qm2czB2EJ5jQNykaUiL2sa0PgU7ly7dOERQXkY2vFEjziLMIOKest7U3wBu57YDDiAvPPBbh8IQFOWSCCDI4vwpSpfRh2JIpDJWGyZcrw4iAXPOKy2B507gIXSRqKq8RqYu9ZHx/sKLolpCjC/3jb5dgb4kllmbktBhCsr0FJwNUpI1njfmCARZkLsDIix2hWILolnewfvfHNwHqGPma5Eu5j1AF4aCyfGknDSrvjqXXuL0A+8Mam4Zg9I8kcFZptmDYsPnlmvWQEhE/s99ID9BF9mvlilhs74hCtgdZXGtxAIRrtNV4LW3XelwLMXRMfNUPHoPahCwkI8lHSseHGyo9hASD5854S9MOUlghkwj/9mLr9Dsp0jc5y13R4JYEl2JdItnXTysb9kJSWB2fw0iLD/6U61We/z6P2Y34cczcBaNFivHGUTIjZnEx9Mn6bT7Dgwlk82BuumocSD6pI9q1H7ua365d3GOOT/K2jRjavRka2axLbzoPRwbrDcPDV8aLbiU2e7uv2e968vPuSVm5/k53E0CU8QaOVhZIWqRhmB1bAgLxlqDAekJGE/P/HhDeuo231qZIatRLuP8WqA70mp50Ff/vgU+4BsDCqAojed11d6GiERGnS23OXO5/OmDjKbgPhjzqQ4/gW5ToQrzp1DU6UKO6NU3DCGPldkiXXAVEXO+aJbYbXo2u+jnyWV2+EvOy60XZE5CPqNC3h/iUkRQWJDFY+k2ChZy05tncQkE1/vOXx5/LiP68EWki6fvNXrMpzfzT5i3TpGqP4k9Oj5xLmLnvRYMFGF8PG+0NpzxJoLojoYVi+VbeCfmPdAFoTihq0X1Rz0knYePbP53N7ihOGeo5Mf/+f/mL/8HKs+BpftpHVkO/vmoawrjsbRXdy/88Ay2bgyK8XAgR9M3xXaxlqYO9Rlq7/hDiR+omoW4ID816nUdAsoMXGeoeQ0J5KZyKh88VaPU3ALOpbE7I6DFpyK+PQELaPT8hdTc9Kd2VIpK1SgWTJb/KDs0/Wk2xZf0EqUtD5AG6SkP0De/S5OGpKA8DLhFUPM3dMwwKmiMtLtmKpsvTUI7VRDS6+vxuNdDcPX3h4Dy8S8rTuAZ5voZqJyuZ9wI2hahXqZvihYKPagzPKJgPqnvzWj2IvAyTaebQz/DfSC5yHLiDYqImi5hbFLX9qlN26W7wjy+p7Uxsx7qjcLT4Erz6SN7YYqYTX9VCXDAM416Vj1tvBiIT5oFgWqOEZwpQPcw5ZY/T3REqWO625zgLgkOnVVd+fjY/ecj5jvpw5Y35igqsvEdY6z83fZXxpQ7+34GTKN9vXcT6maR4RIWrlTuTzTCmULKKJgoyuDbpedXJPbIzOCVGpF0XARb+J7Effhe6U3mOrmcSyPtKjb/jEgk0x1kRDyem6ir/MfPs5TUanvN84L/geafZJniBAFubYyLa6YGdx8LMKG9tmlb0Taimn+QoodnuofvRNRNXjlbU/aCdqnGsKT4U2zkuJB35DgVPNV8cWNCuB+TDJdAFz3+PFiwqQV2UARG+ionReD6z4kMU8R3cUUtZ+9bsUIQpAmmuqNlUc6uYmyhA1p4eiWtNUnu65wzlw3ELnl6liflZll6WoZO/Rzbr4nQq3Sb6VTXhAxX+STDnHrE2eu9QzlI2k3h5u0OD4F4OV0FVWQNzEwBWwT3RehyqgqdIJGjj3igLaxXq+t7LQMxDvhW3HQrM+WjHPprd1oufdh/0F7/Kokm9P9H1NvpQ22CsV9qCHeDX8JlO+QOxfwlQw8HpROF2FeV9p8ZLh0ZhWQ42B1qgse7bOS3B8Y0APAFlxAnFBI6AipLDpbVOx7Xt6HyMkXeU8Fi1TlMfic+K1wOnhMQHzw3bX9t78wRvCIW5l6VVsOqvr3Be6bX4yYWKAX6GjK5eZISHAOWUk2dJ32z/M1nViCRuLXItRJ0ZHSOEdQ1rDKWLdOTRpUWnBLeJ2y4En7BEUrCINMJXDASHfFFKLTGf2Wc+y1hoSapB8j59UKvyWLSn3zOr+3sBmSbns/T/6dUb2yzAgkFzdw9c5dbCmDDdJ1jWy7z97NsjzUd5CNryh7Yl2x8OflXUPBFFOVcn0fNPS4QaoG2xA+GWxZcQYtH7KIxm83U9VYb7rCgo1PbE6AHdYq/UAhhRNKUBbHAtemTpvALwzCN0pn7M7pEsLfLkh45rjYSPUwHmX7TXeoXfRqEoI2zweZ4slLp6rXNcc5SgsaPw2H3mhQJR6t65OHwiysfrqr4K+qBgisuQAAAAA=="

private class Item(val key: String, val label: String, val from: Long, val to: Long, val path: String)

private val GROUPS = listOf(
    "হিসাব" to listOf(
        Item("mode", "ক্যালকুলেটর মোড", 0xFF6EA8FF, 0xFF3A6FE0, "M4 5a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-12a2 2 0 0 1-2-2z M8 7h8v3h-8z M8 14h.01M12 14h.01M16 14h.01M8 17h.01M12 17h.01M16 17h.01"),
        Item("hist", "আগের হিসাব", 0xFFFFA24A, 0xFFF5700A, "M12 8l0 4l2 2 M3.05 11a9 9 0 1 1 .5 4m-.5 5v-5h5"),
        Item("cl", "কাপড়ের হিসাব (গজ-গিরা)", 0xFF5FE08A, 0xFF22B455, "M15 4l6 2v5h-3v8a1 1 0 0 1-1 1h-10a1 1 0 0 1-1-1v-8h-3v-5l6-2a3 3 0 0 0 6 0"),
        Item("age", "বয়সের ক্যালকুলেটর", 0xFFFF7AB0, 0xFFE84A8A, "M4 7a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-12a2 2 0 0 1-2-2v-12z M16 3v4 M8 3v4 M4 11h16 M11 15h1 M12 15v3"),
        Item("pc", "শতকরা হিসাব", 0xFFFFD45A, 0xFFF0A500, "M4.5 7a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0 M14.5 17a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0 M19 5L5 19"),
        Item("tm", "কাঠের CFT হিসাব", 0xFFD99A5B, 0xFF9A6234, "M4 12a8 8 0 1 0 16 0a8 8 0 1 0-16 0 M8.5 12a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0-7 0 M12 12h.01")
    ),
    "রূপান্তর" to listOf(
        Item("temp", "তাপমাত্রা রূপান্তর", 0xFFFF8A78, 0xFFE8432E, "M3 8a2 2 0 1 0 4 0a2 2 0 1 0-4 0 M20 9a3 3 0 0 0-3-3h-1a3 3 0 0 0-3 3v6a3 3 0 0 0 3 3h1a3 3 0 0 0 3-3"),
        Item("wt", "ওজন রূপান্তর", 0xFFB28BFF, 0xFF7A4DF0, "M7 20h10 M6 6l6-1 6 1 M12 3v17 M9 12l-3-6-3 6a3 3 0 0 0 6 0 M21 12l-3-6-3 6a3 3 0 0 0 6 0"),
        Item("len", "দৈর্ঘ্য রূপান্তর", 0xFF5CB0FF, 0xFF2A7DE8, "M19.875 12c.621 0 1.125 .512 1.125 1.143v5.714c0 .631 -.504 1.143 -1.125 1.143h-15.875a1 1 0 0 1 -1 -1v-5.857c0 -.631 .504 -1.143 1.125 -1.143h15.75 M9 12v2 M6 12v3 M12 12v3 M18 12v3 M15 12v2 M3 3v4 M3 5h18 M21 3v4"),
        Item("vl", "তরল রূপান্তর", 0xFF4FD8E8, 0xFF13A6C4, "M7.502 19.423c2.602 2.105 6.395 2.105 8.996 0c2.602-2.105 3.262-5.708 1.566-8.546l-4.89-7.26c-.42-.625-1.287-.803-1.936-.397a1.376 1.376 0 0 0-.41.397l-4.893 7.26c-1.695 2.838-1.035 6.441 1.567 8.546z"),
        Item("db", "ডেটা রূপান্তর", 0xFF7D8BFF, 0xFF4A52E0, "M4 6a8 3 0 1 0 16 0a8 3 0 1 0-16 0 M4 6v6a8 3 0 0 0 16 0v-6 M4 12v6a8 3 0 0 0 16 0v-6"),
        Item("time", "সময় রূপান্তর", 0xFF6FE0C0, 0xFF1FA889, "M3 12a9 9 0 1 0 18 0a9 9 0 0 0-18 0 M12 7v5l3 3")
    ),
    "অন্যান্য" to listOf(
        Item("set", "সেটিংস", 0xFFA7ACB8, 0xFF6B707C, "M14 6m-2 0a2 2 0 1 0 4 0a2 2 0 1 0-4 0 M4 6l8 0 M16 6l4 0 M8 12m-2 0a2 2 0 1 0 4 0a2 2 0 1 0-4 0 M4 12l2 0 M10 12l10 0 M17 18m-2 0a2 2 0 1 0 4 0a2 2 0 1 0-4 0 M4 18l11 0 M19 18l1 0"),
        Item("about", "অ্যাবাউট", 0xFF8FB3C9, 0xFF4F7791, "M3 12a9 9 0 1 0 18 0a9 9 0 0 0-18 0 M12 9h.01 M11 12h1v4h1")
    )
)

/** ২৪×২৪ মাপের রেখা-আইকন */
@Composable
internal fun LineIcon(path: String, color: Color, modifier: Modifier) {
    val p = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier) {
        scale(size.width / 24f, size.height / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(p, color, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun AppIcon(modifier: Modifier) {
    val image = remember {
        val bytes = Base64.decode(ICON, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }
    if (image != null) Image(image, null, modifier) else Spacer(modifier)
}

/** মেনু বোতাম (তিন রেখা) */
@Composable
fun MenuButton(onClick: () -> Unit) {
    Box(Modifier.size(44.dp, 36.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick), Alignment.Center) {
        LineIcon("M4 7h16M4 12h16M4 17h16", DIM_C, Modifier.size(28.dp))
    }
}

/** বাম মেনু: পুরোনো অ্যাপের মতো প্যানেল আসে, তারপর আইটেমগুলো একটার পর একটা ফুটে ওঠে */
@Composable
fun Drawer(open: Boolean, version: String, onClose: () -> Unit, onPick: (String) -> Unit) {
    var shown by remember { mutableStateOf(false) }
    val panel = remember { Animatable(0f) }
    val scrim = remember { Animatable(0f) }
    // খোলার পর থেকে কত মিলিসেকেন্ড গেল (আইটেমের অ্যানিমেশনের ঘড়ি)
    val clock = remember { Animatable(0f) }
    var rows = 0
    GROUPS.forEach { rows += 1 + it.second.size }
    val total = Cfg.ms(rows * 34 + 155 + 380).toFloat()
    LaunchedEffect(open) {
        if (open) {
            panel.snapTo(0f)
            clock.snapTo(0f)
            shown = true
            // মেনু আগে তৈরি হোক, তারপর নড়া শুরু
            withFrameNanos { }
            withFrameNanos { }
            launch { scrim.animateTo(1f, tween(Cfg.ms(260), easing = CSS_EASE)) }
            launch { clock.animateTo(total, tween(total.toInt(), easing = LinearEasing)) }
            panel.animateTo(1f, tween(Cfg.ms(420), easing = CubicBezierEasing(.2f, .85f, .25f, 1f)))
        } else if (shown) {
            clock.snapTo(total)
            launch { scrim.animateTo(0f, tween(Cfg.ms(260), easing = CSS_EASE)) }
            panel.animateTo(0f, tween(Cfg.ms(300), easing = CubicBezierEasing(.4f, 0f, 1f, 1f)))
            shown = false
        }
    }
    if (!shown) return

    val close by rememberUpdatedState(onClose)
    // বাম দিকে ৬০dp টানলে বন্ধ হয়
    val swipe = Modifier.pointerInput(Unit) {
        var moved = 0f
        detectHorizontalDragGestures(onDragStart = { moved = 0f }) { _, dx ->
            moved += dx
            if (moved < -60.dp.toPx()) close()
        }
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = scrim.value }.background(Color.Black.copy(alpha = .52f))
            .then(swipe)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClose)
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier.padding(10.dp).width(minOf(maxWidth * .8f, 312.dp)).fillMaxHeight()
                .graphicsLayer { translationX = -(1f - panel.value) * (size.width + 24.dp.toPx()) }
                .shadow(12.dp, shape).clip(shape).background(KEY_C).border(1.dp, LINE_C, shape)
                .then(swipe)
                // মেনুর ফাঁকা জায়গায় চাপলে যেন বন্ধ না হয়
                .pointerInput(Unit) { detectTapGestures { } }
                .padding(start = 9.dp, end = 9.dp, top = 1.dp, bottom = 9.dp)
        ) {
            Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(Modifier.size(38.dp).shadow(8.dp, RoundedCornerShape(11.dp)).clip(RoundedCornerShape(11.dp)))
                Spacer(Modifier.width(13.dp))
                Column {
                    Text("Sohoj Calculator Pro", color = Theme.p.txt, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text("সংস্করণ $version", Modifier.padding(top = 2.dp).offset(y = 1.dp), color = DIM_C, fontSize = 12.5.sp, lineHeight = 15.sp)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Theme.p.txt.copy(alpha = .2f)))
            val scroll = rememberScrollState()
            Column(Modifier.weight(1f).fillMaxWidth().listFade(scroll).verticalScroll(scroll)) {
                var i = 0
                GROUPS.forEach { (title, items) ->
                    i += 1
                    Text(
                        if (Lang.en && title == "রূপান্তর") "Converters" else title, Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 5.dp),
                        color = DIM_C, fontSize = 14.sp, lineHeight = 16.sp, letterSpacing = .56.sp, fontWeight = FontWeight.Medium
                    )
                    items.forEach { item ->
                        i += 1
                        val delay = i * 34 + 155
                        MenuRow(item, onPick, Modifier.graphicsLayer {
                            val t = ((clock.value - Cfg.ms(delay)) / Cfg.ms(380)).coerceIn(0f, 1f)
                            val v = CSS_EASE_OUT.transform(t)
                            alpha = v
                            translationX = -18.dp.toPx() * (1f - v)
                        })
                    }
                }
            }
        }
    }
}

private val CSS_EASE = CubicBezierEasing(.25f, .1f, .25f, 1f)
private val CSS_EASE_OUT = CubicBezierEasing(0f, 0f, .58f, 1f)

/** তালিকার উপরে/নিচে আরও আইটেম থাকলে সেই কিনারা ঝাপসা হয় */
private fun Modifier.listFade(scroll: ScrollState): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val h = 12.dp.toPx()
        if (scroll.value > 3.dp.toPx()) drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black), 0f, h), blendMode = BlendMode.DstIn
        )
        if (scroll.maxValue - scroll.value > 3.dp.toPx()) drawRect(
            Brush.verticalGradient(listOf(Color.Black, Color.Transparent), size.height - h, size.height), blendMode = BlendMode.DstIn
        )
    }

@Composable
private fun MenuRow(item: Item, onPick: (String) -> Unit, modifier: Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // মোডের সারিতে শুধু সুইচে চাপলে বদলায় (পুরোনো অ্যাপের মতো)
    val mode = item.key == "mode"
    // ইংরেজিতে লেখা একটু ছোট ও মোটা
    val size = if (Lang.en) 16 else 17
    val weight = if (Lang.en) FontWeight.SemiBold else FontWeight.Normal
    // মোড বদলালে সারিটা এক ঝলক রং ধরে, আর আইকনটা একটু ফুলে ওঠে
    val pulse = remember { Animatable(0f) }
    var lastShop by remember { mutableStateOf(Cfg.shop) }
    LaunchedEffect(Cfg.shop) {
        if (mode && lastShop != Cfg.shop) {
            lastShop = Cfg.shop
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(Cfg.ms(550), easing = LinearEasing))
        }
    }
    fun wave() = kotlin.math.sin(pulse.value * Math.PI).toFloat().coerceIn(0f, 1f)
    val flash = ACC_C
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (pressed && !mode) Color(0x33808080) else Color.Transparent)
            .drawBehind { if (mode) drawRect(flash.copy(alpha = .22f * wave())) }
            .then(if (mode) Modifier else Modifier.clickable(source, null) { onPick(item.key) })
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp)
                .graphicsLayer { val k = 1f + .22f * wave(); scaleX = k; scaleY = k }
                .shadow(6.dp, RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(Color(item.from), Color(item.to))), RoundedCornerShape(10.dp)),
            Alignment.Center
        ) { LineIcon(item.path, Color.White, Modifier.size(20.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(item.label, color = Theme.p.txt, fontSize = size.sp, lineHeight = (size * 1.25f).sp, fontWeight = weight)
            if (mode) Text(if (Cfg.shop) "দোকান মোড" else "সাধারণ মোড", Modifier.padding(top = 1.dp), color = DIM_C, fontSize = 12.sp, lineHeight = 15.sp)
        }
        if (mode) ModeSwitch(!Cfg.shop) { onPick(item.key) }
    }
}

/** সাধারণ মোডে গোলা ডানে, দোকান মোডে বামে; রং দুই অবস্থাতেই একই */
@Composable
private fun ModeSwitch(on: Boolean, onToggle: () -> Unit) {
    val x by animateDpAsState(if (on) 20.dp else 0.dp, tween(Cfg.ms(200), easing = CSS_EASE), label = "mode")
    // চাপার জায়গা দেখতে যতটা, তার চেয়ে বড়
    Box(
        Modifier.layout { m, c ->
            val p = m.measure(Constraints.fixed(60.dp.roundToPx(), 36.dp.roundToPx()))
            layout(40.dp.roundToPx(), 20.dp.roundToPx()) { p.place(-10.dp.roundToPx(), -8.dp.roundToPx()) }
        }.toggleable(on, remember { MutableInteractionSource() }, null, role = Role.Switch) { onToggle() },
        Alignment.Center
    ) {
        Box(Modifier.size(40.dp, 20.dp).background(ACC_C, RoundedCornerShape(10.dp)).padding(2.dp), Alignment.CenterStart) {
            Box(Modifier.offset(x = x).size(16.dp).shadow(9.dp, RoundedCornerShape(50)).background(Color.White, RoundedCornerShape(50)))
        }
    }
}

/** ডান থেকে সরে এসে খোলে, আবার ডানে সরে বন্ধ হয় */
@Composable
fun AboutScreen(open: Boolean, version: String, onBack: () -> Unit) {
    val dx = with(LocalDensity.current) { 100.dp.roundToPx() }
    val inEase = CubicBezierEasing(.2f, .85f, .25f, 1f)
    val outEase = CubicBezierEasing(.4f, 0f, 1f, 1f)
    AnimatedVisibility(
        open,
        enter = slideInHorizontally(tween(Cfg.ms(500), easing = inEase)) { dx } + fadeIn(tween(Cfg.ms(500), easing = inEase)),
        exit = slideOutHorizontally(tween(Cfg.ms(380), easing = outEase)) { dx } + fadeOut(tween(Cfg.ms(380), easing = outEase))
    ) { AboutPage(version, onBack) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutPage(version: String, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(BG_C)
            // নিচের বোতামে যেন চাপ না যায়
            .clickable(remember { MutableInteractionSource() }, null) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(KEY_C).clickable(onClick = onBack), Alignment.Center) {
                LineIcon("M15 5l-7 7 7 7", Theme.p.txt, Modifier.size(24.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text("অ্যাবাউট", color = Theme.p.txt, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        }
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(6.dp))
            AppIcon(Modifier.size(52.dp).shadow(12.dp, RoundedCornerShape(13.dp)).clip(RoundedCornerShape(13.dp)))
            Spacer(Modifier.height(8.dp))
            Text("Sohoj Calculator Pro", color = Theme.p.txt, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold)
            Pill("সংস্করণ $version", DIM_C, Modifier.padding(top = 6.dp), 13, 4, 14)
            UpdateSection(version)
            if (StartTime.text.isNotEmpty()) {
                Text(StartTime.text, Modifier.padding(top = if (Updater.found > 0) 10.dp else 2.dp), color = DIM_C, fontSize = 12.5.sp, textAlign = TextAlign.Center)
            }
            AboutBox(Modifier.padding(top = 10.dp)) {
                Text("তৈরি করেছেন", color = DIM_C, fontSize = 12.sp, lineHeight = 14.sp)
                Text("আব্দুল কাদের", Modifier.padding(top = 2.dp), color = ACC_C, fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                if (!Lang.en) Text("ABDUL KADER", Modifier.padding(top = 2.dp), color = DIM_C, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 3.sp)
                Box(Modifier.padding(top = 10.dp, bottom = 10.dp).size(48.dp, 1.dp).background(Color(0xB3878796)))
                Text("কোডিং সহায়তা · Claude AI", color = DIM_C, fontSize = 12.sp, lineHeight = 14.sp)
            }
            AboutBox(Modifier.padding(top = 26.dp)) {
                Text("বাংলা ক্যালকুলেটর, সাথে কাপড়, কাঠ, বয়স ও ইউনিট রূপান্তরের হিসাব।", color = Theme.p.txt, fontSize = 14.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "মেমোরি ও আগের হিসাবের ইতিহাস", "কাপড়ের হিসাব (গজ-গিরা)", "কাঠের CFT হিসাব",
                        "বয়সের ক্যালকুলেটর", "শতকরা হিসাব", "ওজন, দৈর্ঘ্য, তরল, তাপমাত্রা, ডেটা ও সময় রূপান্তর"
                    ).forEach { Pill(it, DIM_C, Modifier) }
                }
            }
            AboutBox(Modifier.padding(top = 26.dp), PaddingValues(horizontal = 16.dp, vertical = 14.dp)) { Text(
                "ইন্টারনেট ছাড়াই চলে · বিজ্ঞাপন নেই · কোনো তথ্য জমা বা পাঠানো হয় না (শুধু আপডেট দেখুন চাপলে GitHub থেকে সর্বশেষ ভার্সন জানা হয়)",
                color = DIM_C, fontSize = 12.5.sp, lineHeight = 20.sp, textAlign = TextAlign.Center
            ) }
            Text("© 2026 আব্দুল কাদের", Modifier.padding(top = 26.dp, bottom = 64.dp), color = DIM_C, fontSize = 12.5.sp)
        }
    }
}

private const val IC_REFRESH = "M21 12a9 9 0 1 1-3-6.7L21 8 M21 3v5h-5"
private const val IC_DOWNLOAD = "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M7 10l5 5 5-5 M12 15V3"

@Composable
private fun UpdateSection(version: String) {
    val context = LocalContext.current
    val u = Updater
    if (u.found == 0) {
        val (label, color) = when (u.state) {
            Updater.Check.BUSY -> "দেখা হচ্ছে…" to ACC_C
            Updater.Check.LATEST -> "✔ সর্বশেষ ভার্সনেই আছেন" to Color(0xFF1FA65A)
            Updater.Check.FAILED -> "✖ দেখা যায়নি" to Color(0xFFEF4D3A)
            Updater.Check.IDLE -> "আপডেট আছে কিনা দেখুন" to ACC_C
        }
        val result = u.state == Updater.Check.LATEST || u.state == Updater.Check.FAILED
        SmallButton(
            label, if (result) null else IC_REFRESH, color,
            border = if (result) color else DIM_C.copy(alpha = .45f),
            enabled = u.state != Updater.Check.BUSY
        ) { u.look(version) }
    } else {
        Text("নতুন ভার্সন আছে: 0.${u.found}", Modifier.padding(top = 8.dp), color = ACC_C, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
    if (u.message.isNotEmpty()) {
        Text(u.message, Modifier.padding(top = 8.dp), color = DIM_C, fontSize = 13.sp, textAlign = TextAlign.Center)
    } else if (u.found == 0) {
        Spacer(Modifier.height(8.dp))
    }
    if (u.found > 0) {
        SmallButton(u.button, IC_DOWNLOAD, Color.White, fill = ACC_C, border = ACC_C, enabled = !u.downloading) { u.install(context) }
        if (u.browser) SmallButton("ব্রাউজারে ডাউনলোড পাতা খুলুন", null, ACC_C, border = ACC_C) { u.openPage(context) }
    }
}

@Composable
private fun SmallButton(
    text: String, icon: String?, color: Color, border: Color, fill: Color = Color.Transparent,
    enabled: Boolean = true, onClick: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    Row(
        Modifier.padding(top = 10.dp).height(26.dp).alpha(if (enabled) 1f else .55f).clip(shape)
            .background(fill).border(1.dp, border, shape)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            LineIcon(icon, color, Modifier.size(13.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun Pill(text: String, color: Color, modifier: Modifier, x: Int = 12, y: Int = 6, line: Int = 17) {
    Text(
        text,
        modifier.border(1.dp, Color(0x99878796), RoundedCornerShape(20.dp)).padding(horizontal = x.dp, vertical = y.dp),
        color = color, fontSize = 12.sp, lineHeight = line.sp, textAlign = TextAlign.Center
    )
}

@Composable
private fun AboutBox(modifier: Modifier, inner: PaddingValues = PaddingValues(16.dp), content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().background(KEY_C, RoundedCornerShape(18.dp)).padding(inner),
        horizontalAlignment = Alignment.CenterHorizontally, content = content
    )
}
