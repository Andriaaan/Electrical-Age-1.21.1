package mods.eln.registry;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.UnaryOperator;

/** The block register with the later versions' registerBlock(name, factory, properties-operator) form. */
public final class ElnBlocks extends DeferredRegister.Blocks {
    public ElnBlocks(String namespace) {
        super(namespace);
    }

    public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> factory,
                                                            UnaryOperator<BlockBehaviour.Properties> props) {
        return register(name, () -> factory.apply(props.apply(BlockBehaviour.Properties.of())));
    }

    public DeferredBlock<Block> registerSimpleBlock(String name, UnaryOperator<BlockBehaviour.Properties> props) {
        return registerBlock(name, Block::new, props);
    }
}
