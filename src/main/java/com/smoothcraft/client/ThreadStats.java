package com.smoothcraft.client;

import net.minecraft.util.Util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.ForkJoinPool;

/**
 * 后台线程池诊断。
 *
 * Minecraft 把区块网格编译、光照这类重活放在 {@link Util#backgroundExecutor()} 的
 * ForkJoinPool 里，线程数约等于 CPU 核数。这里只读几个统计值，用来判断：
 *   后台是不是已经跑满？任务有没有积压？加线程到底有没有用？
 *
 * 读取都是 O(1)~O(线程数) 的轻量操作，可以在 HUD 每帧调用，不会造成卡顿。
 */
public final class ThreadStats {
	private ThreadStats() {
	}

	/**
	 * 取一次线程池快照。
	 * 返回 null 表示当前不是 ForkJoinPool（CPU 核数极少时会退化成单线程执行器）或读取失败。
	 *
	 * 注意：ForkJoinPool 的线程是**按需创建**的，启动早期 getPoolSize() 可能是 0，
	 * 所以「容量」一律用 getParallelism()（构造时就确定的目标并行度），不会误报。
	 */
	public static Snapshot snapshot() {
		try {
			ExecutorService service = Util.backgroundExecutor().service();
			if (service instanceof ForkJoinPool pool) {
				return new Snapshot(
					pool.getParallelism(),
					pool.getPoolSize(),
					pool.getActiveThreadCount(),
					pool.getQueuedSubmissionCount(),
					pool.getQueuedTaskCount()
				);
			}
			return null;
		} catch (Throwable t) {
			return null;
		}
	}

	/**
	 * @param parallelism      目标并行度（约等于可用 CPU 核数，构造时确定）
	 * @param poolSize         已创建的实际线程数（按需增长，可能小于 parallelism）
	 * @param activeThreads    估计的活跃线程数（正在执行或即将执行任务）
	 * @param queuedSubmissions 已提交但尚未开始执行的任务数（积压量）
	 * @param queuedTasks      所有工作队列里的任务总数
	 */
	public record Snapshot(int parallelism, int poolSize, int activeThreads, int queuedSubmissions, long queuedTasks) {
	}
}
