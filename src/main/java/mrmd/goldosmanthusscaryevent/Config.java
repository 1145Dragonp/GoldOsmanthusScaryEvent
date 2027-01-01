package mrmd.goldosmanthusscaryevent;


/**
 * 配置汇总入口：各功能自己写一份 {@code XxxConfig}（构造时 push 自己的小节），
 * 这里按顺序实例化，最后 build 成唯一一份 COMMON 配置。
 * <p>
 * 新功能加配置只需要在这里多写一行，不动别的功能的键。
 */
public class Config {

    private Config() {
    }
}
